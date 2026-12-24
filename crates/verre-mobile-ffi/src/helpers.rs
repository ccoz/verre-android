use std::collections::{HashMap, HashSet};

use verre_client::ThreadTimeline;
use verre_proto::{ContentBlock, Item, ItemKind, StopReason, ToolCall, ToolStatus};

use crate::types::{FfiMessageEditAction, FfiMessageEditEntry, FfiSubagentStep};

/// Rejects empty or synthetic `acp:` / `replay:` turn IDs (matching Verre backend fork validation).
pub fn is_native_fork_turn_id(turn_id: Option<&str>) -> bool {
    let Some(raw) = turn_id else {
        return false;
    };
    let trimmed = raw.trim();
    !trimmed.is_empty() && !trimmed.starts_with("acp:") && !trimmed.starts_with("replay:")
}

/// Extracts the question behind a `/btw` command in text, or `None` for any other message.
pub fn side_question_of_text(text: &str) -> Option<String> {
    let trimmed = text.trim();
    let rest = trimmed.strip_prefix("/btw")?;
    if rest.is_empty() {
        Some(String::new())
    } else if rest.chars().next().is_some_and(char::is_whitespace) {
        Some(rest.trim_start().to_owned())
    } else {
        None
    }
}

/// Formats a provider's resume command template tokens (`{id}` placeholder) for a thread's native ID.
pub fn format_resume_command(template: &[String], native_id: &str) -> Option<String> {
    let id = native_id.trim();
    if id.is_empty() || template.is_empty() {
        return None;
    }
    let mut replaced = false;
    let mut parts: Vec<String> = template
        .iter()
        .map(|tok| {
            if tok.contains("{id}") {
                replaced = true;
                tok.replace("{id}", id)
            } else {
                tok.clone()
            }
        })
        .collect();
    if !replaced {
        parts.push(id.to_owned());
    }
    Some(parts.join(" "))
}

fn turn_openers(items: &[Item], has_more: bool) -> HashSet<String> {
    let mut opened = HashSet::new();
    if has_more {
        if let Some(tid) = items.first().and_then(|i| i.turn_id.as_deref()) {
            opened.insert(tid.to_owned());
        }
    }
    let mut openers = HashSet::new();
    for item in items {
        if !matches!(item.kind, ItemKind::UserMessage { .. }) {
            continue;
        }
        let Some(tid) = item.turn_id.as_deref() else {
            continue;
        };
        if !opened.insert(tid.to_owned()) {
            continue;
        }
        openers.insert(item.id.clone());
    }
    openers
}

/// Maps each editable user message ID in `items` to the native edit action supported by the agent
/// (1:1 parity with `verre-remote` / Verre `historyEdit.ts`).
pub fn resolve_message_edit_entries(
    items: &[Item],
    has_more: bool,
    can_rollback: bool,
    can_fork_at_turn: bool,
    last_user_message_id: Option<&str>,
) -> Vec<FfiMessageEditEntry> {
    let mut actions: HashMap<String, FfiMessageEditAction> = HashMap::new();
    if can_rollback {
        if last_user_message_id.is_none() {
            return Vec::new();
        }
        let openers = turn_openers(items, has_more);
        for item in items {
            if matches!(item.kind, ItemKind::UserMessage { .. }) {
                if let Some(tid) = item.turn_id.as_deref() {
                    if openers.contains(&item.id) {
                        actions.insert(
                            item.id.clone(),
                            FfiMessageEditAction::Rollback {
                                turn_id: tid.to_owned(),
                            },
                        );
                    }
                }
            }
        }
    } else if can_fork_at_turn {
        let mut opened_turns = HashSet::new();
        if has_more {
            if let Some(tid) = items.first().and_then(|i| i.turn_id.as_deref()) {
                opened_turns.insert(tid.to_owned());
            }
        }
        let mut seen_conversation = has_more;
        let mut in_turn = has_more;
        let mut prev_turn_fork_id: Option<String> = None;

        for item in items {
            match &item.kind {
                ItemKind::TurnEnd { stop_reason, .. } => {
                    seen_conversation = true;
                    in_turn = false;
                    prev_turn_fork_id =
                        if !matches!(stop_reason, StopReason::Cancelled | StopReason::Error)
                            && is_native_fork_turn_id(item.turn_id.as_deref())
                        {
                            item.turn_id.clone()
                        } else {
                            None
                        };
                }
                ItemKind::UserMessage { .. } => {
                    let opens_turn = match item.turn_id.as_deref() {
                        Some(tid) => opened_turns.insert(tid.to_owned()),
                        None => !in_turn,
                    };
                    if opens_turn {
                        if !seen_conversation {
                            actions.insert(item.id.clone(), FfiMessageEditAction::NewThread);
                        } else if let Some(fork_id) = prev_turn_fork_id.take() {
                            actions.insert(
                                item.id.clone(),
                                FfiMessageEditAction::Fork { turn_id: fork_id },
                            );
                        }
                    }
                    seen_conversation = true;
                    in_turn = true;
                    prev_turn_fork_id = None;
                }
                ItemKind::Notice { .. } => {}
                _ => {
                    seen_conversation = true;
                    in_turn = true;
                    prev_turn_fork_id = None;
                }
            }
        }
    }

    items
        .iter()
        .filter_map(|item| {
            actions
                .get(&item.id)
                .cloned()
                .map(|action| FfiMessageEditEntry {
                    item_id: item.id.clone(),
                    action,
                })
        })
        .collect()
}

/// Extracts nested subagent steps embedded inside `call.output.subagentItems`
/// (e.g. Claude Code inline subagents, matching Verre v0.7.9).
pub fn extract_subagent_steps(call: &ToolCall) -> Vec<FfiSubagentStep> {
    let Some(nested) = call
        .output
        .as_ref()
        .and_then(|v| v.as_object())
        .and_then(|o| o.get("subagentItems"))
        .and_then(|v| v.as_array())
    else {
        return Vec::new();
    };
    let live = call.status == ToolStatus::InProgress;
    let mut out = Vec::with_capacity(nested.len());
    for raw in nested {
        let Some(obj) = raw.as_object() else {
            continue;
        };
        let Some(id) = obj.get("id").and_then(|v| v.as_str()) else {
            continue;
        };
        let Some(kind_val) = obj.get("kind").filter(|v| v.is_object()) else {
            continue;
        };
        let Ok(kind) = serde_json::from_value::<ItemKind>(kind_val.clone()) else {
            continue;
        };
        let ts = obj.get("ts").and_then(|v| v.as_i64());
        match kind {
            ItemKind::ToolCall(tc) => {
                let status = match tc.status {
                    ToolStatus::Pending => "pending",
                    ToolStatus::InProgress if live => "in_progress",
                    ToolStatus::InProgress => "completed",
                    ToolStatus::Completed => "completed",
                    ToolStatus::Failed => "failed",
                    ToolStatus::Cancelled => "cancelled",
                }
                .to_owned();
                let title = if !tc.title.trim().is_empty() {
                    tc.title
                } else {
                    tc.name.unwrap_or_else(|| "Tool".into())
                };
                out.push(FfiSubagentStep {
                    id: id.to_owned(),
                    kind: "tool".into(),
                    title,
                    detail: tc
                        .input
                        .and_then(|val| serde_json::to_string_pretty(&val).ok()),
                    status,
                    ts,
                });
            }
            ItemKind::Reasoning { text, streaming } if !text.trim().is_empty() => {
                let first = text.trim().lines().next().unwrap_or("Thinking").to_owned();
                out.push(FfiSubagentStep {
                    id: id.to_owned(),
                    kind: "reasoning".into(),
                    title: first,
                    detail: Some(text),
                    status: if streaming && live {
                        "in_progress".into()
                    } else {
                        "completed".into()
                    },
                    ts,
                });
            }
            ItemKind::AgentMessage { text, streaming } if !text.trim().is_empty() => {
                let first = text.trim().lines().next().unwrap_or("Message").to_owned();
                out.push(FfiSubagentStep {
                    id: id.to_owned(),
                    kind: "message".into(),
                    title: first,
                    detail: Some(text),
                    status: if streaming && live {
                        "in_progress".into()
                    } else {
                        "completed".into()
                    },
                    ts,
                });
            }
            ItemKind::Notice { text, .. } => {
                out.push(FfiSubagentStep {
                    id: id.to_owned(),
                    kind: "notice".into(),
                    title: text,
                    detail: None,
                    status: "completed".into(),
                    ts,
                });
            }
            _ => {}
        }
    }
    out
}

/// Formats a thread timeline into clean Markdown for copy/share/export (matching `verre-remote`).
pub fn format_thread_as_markdown(timeline: &ThreadTimeline, agent_name: &str) -> String {
    let mut out = String::new();
    let title = if timeline.thread.title.trim().is_empty() {
        "Conversation"
    } else {
        timeline.thread.title.trim()
    };
    out.push_str(&format!("# {title}\n\n"));
    out.push_str(&format!("- **Agent**: {agent_name}\n"));
    if let Some(cwd) = timeline.thread.cwd.as_deref().filter(|s| !s.is_empty()) {
        out.push_str(&format!("- **Workspace**: `{cwd}`\n"));
    }
    out.push_str("\n---\n\n");

    for item in &timeline.items {
        match &item.kind {
            ItemKind::UserMessage { content } => {
                out.push_str("## User\n\n");
                for block in content {
                    match block {
                        ContentBlock::Text { text } if !text.is_empty() => {
                            out.push_str(text);
                            out.push_str("\n\n");
                        }
                        ContentBlock::File { path, .. } => {
                            out.push_str(&format!("- File: `{path}`\n"));
                        }
                        ContentBlock::Image { mime_type, .. } => {
                            out.push_str(&format!("- Image (`{mime_type}`)\n"));
                        }
                        _ => {}
                    }
                }
            }
            ItemKind::AgentMessage { text, .. } if !text.trim().is_empty() => {
                out.push_str(&format!("## {agent_name}\n\n"));
                out.push_str(text.trim());
                out.push_str("\n\n");
            }
            ItemKind::ToolCall(tc) => {
                let heading = if tc.title.trim().is_empty() {
                    tc.name.as_deref().unwrap_or("Tool")
                } else {
                    tc.title.trim()
                };
                out.push_str(&format!("> Tool: `{heading}`\n\n"));
            }
            ItemKind::Notice { text, .. } if !text.trim().is_empty() => {
                out.push_str(&format!("> Notice: {}\n\n", text.trim()));
            }
            _ => {}
        }
    }
    out
}
