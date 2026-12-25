use std::collections::HashMap;

use verre_client::{
    AlertKind, ClientError, ConnectionState, HealthInfo, LocalAlert, ParsedPairingInput,
    ThreadTimeline,
};
use verre_proto::{
    rpc::{
        AppInfo, AuthSession, FilePreviewContent, FsEntry, FsListResult, GitDiffResult,
        GitFileChange, GitStatusResult, RemoteDevice, RemoteStatus, RewindFilesResult, SearchHit,
        ThreadFindMatch, VoiceStatus, WorkspaceFileResult,
    },
    AgentInfo, AgentKind, AuthState, ConfigCategory, ConfigChoice, ConfigOption, ContentBlock,
    InteractionRequest, Item, ItemKind, MentionKind, MentionTarget, NoticeLevel, PermissionOption,
    PermissionOptionKind, PlanEntry, PlanStatus, Project, Question, QuestionChoice, RateLimit,
    RawDirection, RawEntry, RequestBody, RequestResolution, SideAnswer, SlashCommand, StopReason,
    ThreadSource, ThreadStatus, ThreadSummary, ThreadUsage, TokenUsage, ToolCall, ToolContent,
    ToolFileStats, ToolKind, ToolLocation, ToolStatus, TurnRun,
};

use crate::helpers::extract_subagent_steps;

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum FfiError {
    #[error("Invalid URL: {detail}")]
    InvalidUrl { detail: String },
    #[error("Authentication required: {detail}")]
    Unauthorized { detail: String },
    #[error("Too many requests: {detail}")]
    RateLimited { detail: String },
    #[error("HTTP {status}: {detail}")]
    Http { status: u16, detail: String },
    #[error("Network error: {detail}")]
    Network { detail: String },
    #[error("Request timed out")]
    Timeout,
    #[error("Connection lost")]
    Disconnected,
    #[error("Delivery could not be confirmed: {detail}")]
    DeliveryUnknown { detail: String },
    #[error("Background work is still running: {detail}")]
    BackgroundWork { detail: String },
    #[error("Request cancelled: {detail}")]
    Cancelled { detail: String },
    #[error("{detail}")]
    Other { detail: String },
}

impl From<ClientError> for FfiError {
    fn from(err: ClientError) -> Self {
        match err {
            ClientError::InvalidUrl(detail) => Self::InvalidUrl { detail },
            ClientError::Unauthorized(detail) => Self::Unauthorized { detail },
            ClientError::RateLimited(detail) => Self::RateLimited { detail },
            ClientError::Http { status, message } => Self::Http {
                status,
                detail: message,
            },
            ClientError::Network(detail) => Self::Network { detail },
            ClientError::Timeout => Self::Timeout,
            ClientError::Disconnected => Self::Disconnected,
            ClientError::DeliveryUnknown(detail) => Self::DeliveryUnknown { detail },
            ClientError::BackgroundWork(detail) => Self::BackgroundWork { detail },
            ClientError::Cancelled(detail) => Self::Cancelled { detail },
            ClientError::Protocol(detail) => Self::Other { detail },
            ClientError::Rpc { message, .. } => Self::Other { detail: message },
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiPairingInput {
    pub origin: String,
    pub is_https: bool,
    pub code: Option<String>,
}

impl From<ParsedPairingInput> for FfiPairingInput {
    fn from(value: ParsedPairingInput) -> Self {
        Self {
            origin: value.server.origin().to_owned(),
            is_https: value.server.is_https(),
            code: value.code,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiHealthInfo {
    pub ok: bool,
    pub version: String,
}

impl From<HealthInfo> for FfiHealthInfo {
    fn from(value: HealthInfo) -> Self {
        Self {
            ok: value.ok,
            version: value.version,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiAuthSession {
    pub session: String,
    pub remote_client: bool,
}

impl From<AuthSession> for FfiAuthSession {
    fn from(value: AuthSession) -> Self {
        Self {
            session: value.session,
            remote_client: value.remote_client,
        }
    }
}

#[derive(Debug, Clone, uniffi::Enum)]
pub enum FfiConnectionState {
    Connecting,
    Connected { reconnected: bool },
    Reconnecting { attempt: u32, reason: String },
    Unauthorized { message: String },
    Disconnected,
}

impl From<ConnectionState> for FfiConnectionState {
    fn from(value: ConnectionState) -> Self {
        match value {
            ConnectionState::Connecting => Self::Connecting,
            ConnectionState::Connected { reconnected } => Self::Connected { reconnected },
            ConnectionState::Reconnecting { attempt, reason } => {
                Self::Reconnecting { attempt, reason }
            }
            ConnectionState::Unauthorized { message } => Self::Unauthorized { message },
            ConnectionState::Disconnected => Self::Disconnected,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiAppInfo {
    pub version: String,
    pub platform: String,
    pub hostname: String,
    pub home_dir: String,
    pub quick_chat_dirs: Vec<String>,
    pub manage_host: bool,
    pub remote_client: bool,
    pub index_error: Option<String>,
    pub self_update: bool,
}

impl From<AppInfo> for FfiAppInfo {
    fn from(v: AppInfo) -> Self {
        Self {
            version: v.version,
            platform: v.platform,
            hostname: v.hostname,
            home_dir: v.home_dir,
            quick_chat_dirs: v.quick_chat_dirs,
            manage_host: v.manage_host,
            remote_client: v.remote_client,
            index_error: v.index_error,
            self_update: v.self_update,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiRateLimit {
    pub label: String,
    pub used_percent: f64,
    pub resets_at: Option<i64>,
    pub detail: Option<String>,
}

impl From<RateLimit> for FfiRateLimit {
    fn from(v: RateLimit) -> Self {
        Self {
            label: v.label,
            used_percent: v.used_percent,
            resets_at: v.resets_at,
            detail: v.detail,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiAgentInfo {
    pub id: String,
    pub name: String,
    pub kind: String,
    pub installed: bool,
    pub version: Option<String>,
    pub auth_state: String,
    pub account: Option<String>,
    pub provider: Option<String>,
    pub error: Option<String>,
    pub image_input: bool,
    pub mid_turn_input: bool,
    pub resume: bool,
    pub fork_whole: bool,
    pub fork_at_turn: bool,
    pub side_question: bool,
    pub side_question_history: bool,
    pub history_rollback: bool,
    pub history_rewind_files: bool,
    pub history_preview_rewind_files: bool,
    pub mention_targets: bool,
    pub native_rename: bool,
    pub native_delete: bool,
    pub native_archive: bool,
    pub resume_command: Option<Vec<String>>,
    pub rate_limits: Vec<FfiRateLimit>,
    pub rate_limits_updated_at: Option<i64>,
    pub rate_limits_source: Option<String>,
    pub rate_limits_external: bool,
}

impl From<AgentInfo> for FfiAgentInfo {
    fn from(v: AgentInfo) -> Self {
        let kind = match v.kind {
            AgentKind::Claude => "claude",
            AgentKind::Codex => "codex",
            AgentKind::Acp => "acp",
        }
        .to_owned();
        let auth_state = match v.auth.state {
            AuthState::Ok => "ok",
            AuthState::Required => "required",
            AuthState::Unknown => "unknown",
        }
        .to_owned();
        Self {
            id: v.id,
            name: v.name,
            kind,
            installed: v.installed,
            version: v.version,
            auth_state,
            account: v.auth.account,
            provider: v.auth.provider,
            error: v.error,
            image_input: v.capabilities.image_input,
            mid_turn_input: v.capabilities.mid_turn_input,
            resume: v.capabilities.resume,
            fork_whole: v.capabilities.fork.whole,
            fork_at_turn: v.capabilities.fork.at_turn,
            side_question: v.capabilities.side_question,
            side_question_history: v.capabilities.side_question_history,
            history_rollback: v.capabilities.history_edit.rollback_conversation,
            history_rewind_files: v.capabilities.history_edit.rewind_files,
            history_preview_rewind_files: v.capabilities.history_edit.preview_rewind_files,
            mention_targets: v.capabilities.mention_targets,
            native_rename: v.capabilities.session_management.rename,
            native_delete: v.capabilities.session_management.delete,
            native_archive: v.capabilities.session_management.archive,
            resume_command: v.capabilities.session_management.resume_command,
            rate_limits: v.rate_limits.into_iter().map(Into::into).collect(),
            rate_limits_updated_at: v.rate_limits_updated_at,
            rate_limits_source: v.rate_limits_source,
            rate_limits_external: v.rate_limits_external,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiProject {
    pub path: String,
    pub name: String,
    pub exists: bool,
    pub pinned: bool,
    pub hidden: bool,
    pub added: bool,
    pub root_thread_count: u32,
    pub last_activity_at: Option<i64>,
}

impl From<Project> for FfiProject {
    fn from(v: Project) -> Self {
        Self {
            path: v.path,
            name: v.name,
            exists: v.exists,
            pinned: v.pinned,
            hidden: v.hidden,
            added: v.added,
            root_thread_count: v.root_thread_count,
            last_activity_at: v.last_root_activity_at.or(v.last_activity_at),
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum FfiThreadStatus {
    Idle,
    Running,
    AwaitingInput,
    Error,
}

impl From<ThreadStatus> for FfiThreadStatus {
    fn from(v: ThreadStatus) -> Self {
        match v {
            ThreadStatus::Idle => Self::Idle,
            ThreadStatus::Running => Self::Running,
            ThreadStatus::AwaitingInput => Self::AwaitingInput,
            ThreadStatus::Error => Self::Error,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiThreadSummary {
    pub id: String,
    pub agent_id: String,
    pub native_id: String,
    pub title: String,
    pub preview: Option<String>,
    pub cwd: Option<String>,
    pub created_at: Option<i64>,
    pub updated_at: i64,
    pub source: String,
    pub status: FfiThreadStatus,
    pub open_question: bool,
    pub live: bool,
    pub resumable: bool,
    pub parent_thread_id: Option<String>,
    pub child_count: u32,
    pub model: Option<String>,
    pub archived: bool,
    pub pinned: bool,
    pub internal: bool,
    pub unseen_failure_id: Option<String>,
}

impl From<ThreadSummary> for FfiThreadSummary {
    fn from(v: ThreadSummary) -> Self {
        let source = match v.source {
            ThreadSource::Verre => "verre",
            ThreadSource::Desktop => "desktop",
            ThreadSource::Cli => "cli",
            ThreadSource::Exec => "exec",
            ThreadSource::Ide => "ide",
            ThreadSource::Cloud => "cloud",
            ThreadSource::Unknown => "unknown",
        }
        .to_owned();
        Self {
            id: v.id,
            agent_id: v.agent_id,
            native_id: v.native_id,
            title: v.title,
            preview: v.preview,
            cwd: v.cwd,
            created_at: v.created_at,
            updated_at: v.updated_at,
            source,
            status: v.status.into(),
            open_question: v.open_question,
            live: v.live,
            resumable: v.resumable,
            parent_thread_id: v.parent.map(|p| p.thread_id),
            child_count: v.child_count,
            model: v.model,
            archived: v.archived,
            pinned: v.pinned,
            internal: v.internal,
            unseen_failure_id: v.unseen_failure_id,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiThreadsPage {
    pub threads: Vec<FfiThreadSummary>,
    pub next_cursor: Option<String>,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum FfiConfigCategory {
    Mode,
    Model,
    ThoughtLevel,
    Other,
}

impl From<ConfigCategory> for FfiConfigCategory {
    fn from(v: ConfigCategory) -> Self {
        match v {
            ConfigCategory::Mode => Self::Mode,
            ConfigCategory::Model => Self::Model,
            ConfigCategory::ThoughtLevel => Self::ThoughtLevel,
            ConfigCategory::Other => Self::Other,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiConfigChoice {
    pub value: String,
    pub name: String,
    pub description: Option<String>,
    pub group: Option<String>,
    pub danger: bool,
}

impl From<ConfigChoice> for FfiConfigChoice {
    fn from(v: ConfigChoice) -> Self {
        Self {
            value: v.value,
            name: v.name,
            description: v.description,
            group: v.group,
            danger: v.danger,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiConfigOption {
    pub id: String,
    pub name: String,
    pub description: Option<String>,
    pub category: FfiConfigCategory,
    pub current_value: String,
    pub choices: Vec<FfiConfigChoice>,
}

impl From<ConfigOption> for FfiConfigOption {
    fn from(v: ConfigOption) -> Self {
        Self {
            id: v.id,
            name: v.name,
            description: v.description,
            category: v.category.into(),
            current_value: v.current_value,
            choices: v.choices.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiSlashCommand {
    pub name: String,
    pub description: Option<String>,
    pub input_hint: Option<String>,
    pub native: bool,
    pub leaves_thread: bool,
}

impl From<SlashCommand> for FfiSlashCommand {
    fn from(v: SlashCommand) -> Self {
        Self {
            name: v.name,
            description: v.description,
            input_hint: v.input_hint,
            native: v.native.unwrap_or(false),
            leaves_thread: v.leaves_thread.unwrap_or(false),
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiAgentOptions {
    pub options: Vec<FfiConfigOption>,
    pub commands: Vec<FfiSlashCommand>,
    pub needs_session: bool,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiMentionTarget {
    pub kind: String,
    pub name: String,
    pub description: Option<String>,
    pub insert: String,
}

impl From<MentionTarget> for FfiMentionTarget {
    fn from(v: MentionTarget) -> Self {
        let kind = match v.kind {
            MentionKind::Skill => "skill",
            MentionKind::Plugin => "plugin",
            MentionKind::App => "app",
        }
        .to_owned();
        Self {
            kind,
            name: v.name,
            description: v.description,
            insert: v.insert,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiImageAttachment {
    pub mime_type: String,
    pub base64_data: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiToolFileStats {
    pub path: String,
    pub additions: u32,
    pub deletions: u32,
}

impl From<ToolFileStats> for FfiToolFileStats {
    fn from(v: ToolFileStats) -> Self {
        Self {
            path: v.path,
            additions: v.additions,
            deletions: v.deletions,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiToolContent {
    pub kind: String,
    pub text: Option<String>,
    pub path: Option<String>,
    pub unified_diff: Option<String>,
    pub old_text: Option<String>,
    pub new_text: Option<String>,
    pub command: Option<String>,
    pub exit_code: Option<i32>,
    pub mime_type: Option<String>,
    pub image_base64: Option<String>,
    pub omitted_files: Vec<FfiToolFileStats>,
    pub omitted_subagent: bool,
}

impl From<ToolContent> for FfiToolContent {
    fn from(v: ToolContent) -> Self {
        match v {
            ToolContent::Text { text } => Self {
                kind: "text".into(),
                text: Some(text),
                path: None,
                unified_diff: None,
                old_text: None,
                new_text: None,
                command: None,
                exit_code: None,
                mime_type: None,
                image_base64: None,
                omitted_files: Vec::new(),
                omitted_subagent: false,
            },
            ToolContent::Diff {
                path,
                old_text,
                new_text,
                unified,
            } => Self {
                kind: "diff".into(),
                text: None,
                path: Some(path),
                unified_diff: unified,
                old_text,
                new_text,
                command: None,
                exit_code: None,
                mime_type: None,
                image_base64: None,
                omitted_files: Vec::new(),
                omitted_subagent: false,
            },
            ToolContent::Terminal {
                command,
                output,
                exit_code,
                ..
            } => Self {
                kind: "terminal".into(),
                text: Some(output),
                path: None,
                unified_diff: None,
                old_text: None,
                new_text: None,
                command,
                exit_code,
                mime_type: None,
                image_base64: None,
                omitted_files: Vec::new(),
                omitted_subagent: false,
            },
            ToolContent::Image { mime_type, data } => Self {
                kind: "image".into(),
                text: None,
                path: None,
                unified_diff: None,
                old_text: None,
                new_text: None,
                command: None,
                exit_code: None,
                mime_type: Some(mime_type),
                image_base64: Some(data),
                omitted_files: Vec::new(),
                omitted_subagent: false,
            },
            ToolContent::Omitted {
                files,
                exit_code,
                subagent,
            } => Self {
                kind: "omitted".into(),
                text: None,
                path: None,
                unified_diff: None,
                old_text: None,
                new_text: None,
                command: None,
                exit_code,
                mime_type: None,
                image_base64: None,
                omitted_files: files.into_iter().map(Into::into).collect(),
                omitted_subagent: subagent,
            },
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiToolLocation {
    pub path: String,
    pub line: Option<u32>,
}

impl From<ToolLocation> for FfiToolLocation {
    fn from(v: ToolLocation) -> Self {
        Self {
            path: v.path,
            line: v.line,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiSubagentStep {
    pub id: String,
    pub kind: String,
    pub title: String,
    pub detail: Option<String>,
    pub status: String,
    pub ts: Option<i64>,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiToolCall {
    pub call_id: String,
    pub kind: String,
    pub name: Option<String>,
    pub title: String,
    pub status: String,
    pub input_json: Option<String>,
    pub output_json: Option<String>,
    pub content: Vec<FfiToolContent>,
    pub locations: Vec<FfiToolLocation>,
    pub child_thread_ids: Vec<String>,
    pub subagent_steps: Vec<FfiSubagentStep>,
    pub omitted: bool,
    pub omitted_subagent: bool,
}

impl From<ToolCall> for FfiToolCall {
    fn from(v: ToolCall) -> Self {
        let subagent_steps = extract_subagent_steps(&v);
        let (omitted, omitted_subagent) = match v.content.first() {
            Some(ToolContent::Omitted { subagent, .. }) => (true, *subagent),
            _ => (false, false),
        };
        let kind = match v.kind {
            ToolKind::Read => "read",
            ToolKind::Edit => "edit",
            ToolKind::Delete => "delete",
            ToolKind::Move => "move",
            ToolKind::Search => "search",
            ToolKind::Execute => "execute",
            ToolKind::Think => "think",
            ToolKind::Fetch => "fetch",
            ToolKind::Agent => "agent",
            ToolKind::Mcp => "mcp",
            ToolKind::Other => "other",
        }
        .to_owned();
        let status = match v.status {
            ToolStatus::Pending => "pending",
            ToolStatus::InProgress => "in_progress",
            ToolStatus::Completed => "completed",
            ToolStatus::Failed => "failed",
            ToolStatus::Cancelled => "cancelled",
        }
        .to_owned();
        Self {
            call_id: v.call_id,
            kind,
            name: v.name,
            title: v.title,
            status,
            input_json: v
                .input
                .and_then(|val| serde_json::to_string_pretty(&val).ok()),
            output_json: v
                .output
                .and_then(|val| serde_json::to_string_pretty(&val).ok()),
            content: v.content.into_iter().map(Into::into).collect(),
            locations: v.locations.into_iter().map(Into::into).collect(),
            child_thread_ids: v.child_thread_ids,
            subagent_steps,
            omitted,
            omitted_subagent,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiPlanEntry {
    pub content: String,
    pub status: String,
}

impl From<PlanEntry> for FfiPlanEntry {
    fn from(v: PlanEntry) -> Self {
        let status = match v.status {
            PlanStatus::Pending => "pending",
            PlanStatus::InProgress => "in_progress",
            PlanStatus::Completed => "completed",
        }
        .to_owned();
        Self {
            content: v.content,
            status,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiPermissionOption {
    pub id: String,
    pub label: String,
    pub kind: String,
}

impl From<PermissionOption> for FfiPermissionOption {
    fn from(v: PermissionOption) -> Self {
        let kind = match v.kind {
            PermissionOptionKind::AllowOnce => "allow_once",
            PermissionOptionKind::AllowAlways => "allow_always",
            PermissionOptionKind::RejectOnce => "reject_once",
            PermissionOptionKind::RejectAlways => "reject_always",
        }
        .to_owned();
        Self {
            id: v.id,
            label: v.label,
            kind,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiQuestionChoice {
    pub label: String,
    pub description: Option<String>,
}

impl From<QuestionChoice> for FfiQuestionChoice {
    fn from(v: QuestionChoice) -> Self {
        Self {
            label: v.label,
            description: v.description,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiQuestion {
    pub id: String,
    pub header: Option<String>,
    pub text: String,
    pub choices: Vec<FfiQuestionChoice>,
    pub multi_select: bool,
    pub allow_free_text: bool,
    pub required: bool,
}

impl From<Question> for FfiQuestion {
    fn from(v: Question) -> Self {
        Self {
            id: v.id,
            header: v.header,
            text: v.text,
            choices: v.choices.into_iter().map(Into::into).collect(),
            multi_select: v.multi_select,
            allow_free_text: v.allow_free_text,
            required: v.required,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiInteractionRequest {
    pub request_id: String,
    pub call_id: Option<String>,
    pub title: String,
    pub detail: Option<String>,
    pub is_permission: bool,
    pub permission_options: Vec<FfiPermissionOption>,
    pub questions: Vec<FfiQuestion>,
    pub blocking: bool,
    pub expires_at: Option<i64>,
    pub resolved: bool,
    pub rejected: bool,
    pub cancelled: bool,
    pub timed_out: bool,
    pub resolution_summary: Option<String>,
}

impl From<InteractionRequest> for FfiInteractionRequest {
    fn from(v: InteractionRequest) -> Self {
        let (is_permission, permission_options, questions): (
            bool,
            Vec<FfiPermissionOption>,
            Vec<FfiQuestion>,
        ) = match v.body {
            RequestBody::Permission { options } => (
                true,
                options.into_iter().map(Into::into).collect(),
                Vec::new(),
            ),
            RequestBody::Questions { questions } => (
                false,
                Vec::new(),
                questions.into_iter().map(Into::into).collect(),
            ),
        };
        let (resolved, rejected, cancelled, timed_out, resolution_summary) = match v.resolution {
            None => (false, false, false, false, None),
            Some(RequestResolution::Selected { option_id }) => {
                let matched = permission_options.iter().find(|o| o.id == option_id);
                let is_rejected =
                    matched.is_some_and(|o| o.kind == "reject_once" || o.kind == "reject_always");
                let label = matched.map(|o| o.label.clone()).unwrap_or(option_id);
                (true, is_rejected, false, false, Some(label))
            }
            Some(RequestResolution::Answered { answers }) => {
                let joined = answers
                    .into_values()
                    .flatten()
                    .collect::<Vec<_>>()
                    .join(", ");
                (true, false, false, false, Some(joined))
            }
            Some(RequestResolution::Cancelled) => (true, true, true, false, None),
            Some(RequestResolution::TimedOut) => (true, true, false, true, None),
        };
        Self {
            request_id: v.request_id,
            call_id: v.call_id,
            title: v.title,
            detail: v.detail,
            is_permission,
            permission_options,
            questions,
            blocking: v.blocking,
            expires_at: v.expires_at,
            resolved,
            rejected,
            cancelled,
            timed_out,
            resolution_summary,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiTokenUsage {
    pub input: Option<u64>,
    pub cached_input: Option<u64>,
    pub output: Option<u64>,
    pub reasoning: Option<u64>,
    pub context_used: Option<u64>,
    pub context_window: Option<u64>,
    pub context_percent: Option<u8>,
}

impl From<TokenUsage> for FfiTokenUsage {
    fn from(v: TokenUsage) -> Self {
        Self {
            input: v.input,
            cached_input: v.cached_input,
            output: v.output,
            reasoning: v.reasoning,
            context_used: v.context_used,
            context_window: v.context_window,
            context_percent: v.context_percent,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiTurnRun {
    pub model: Option<String>,
    pub effort: Option<String>,
    pub thinking_ms: Option<u64>,
}

impl From<TurnRun> for FfiTurnRun {
    fn from(v: TurnRun) -> Self {
        Self {
            model: v.model,
            effort: v.effort,
            thinking_ms: v.thinking_ms,
        }
    }
}

#[derive(Debug, Clone, uniffi::Enum)]
pub enum FfiItemKind {
    UserMessage {
        text: String,
        files: Vec<String>,
        image_count: u32,
    },
    AgentMessage {
        text: String,
        streaming: bool,
    },
    Reasoning {
        text: String,
        streaming: bool,
    },
    ToolCall {
        tool: FfiToolCall,
    },
    Plan {
        entries: Vec<FfiPlanEntry>,
    },
    Request {
        request: FfiInteractionRequest,
    },
    Notice {
        level: String,
        text: String,
    },
    TurnEnd {
        stop_reason: String,
        duration_ms: Option<u64>,
        usage: Option<FfiTokenUsage>,
        run: FfiTurnRun,
    },
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiTimelineItem {
    pub id: String,
    pub ordinal: u64,
    pub ts: Option<i64>,
    pub turn_id: Option<String>,
    pub kind: FfiItemKind,
}

impl From<Item> for FfiTimelineItem {
    fn from(v: Item) -> Self {
        let kind = match v.kind {
            ItemKind::UserMessage { content } => {
                let mut texts = Vec::new();
                let mut files = Vec::new();
                let mut image_count = 0u32;
                for block in content {
                    match block {
                        ContentBlock::Text { text } => texts.push(text),
                        ContentBlock::File { path, .. } => files.push(path),
                        ContentBlock::Image { .. } => image_count = image_count.saturating_add(1),
                    }
                }
                FfiItemKind::UserMessage {
                    text: texts.join("\n"),
                    files,
                    image_count,
                }
            }
            ItemKind::AgentMessage { text, streaming } => {
                FfiItemKind::AgentMessage { text, streaming }
            }
            ItemKind::Reasoning { text, streaming } => FfiItemKind::Reasoning { text, streaming },
            ItemKind::ToolCall(tool) => FfiItemKind::ToolCall { tool: tool.into() },
            ItemKind::Plan { entries } => FfiItemKind::Plan {
                entries: entries.into_iter().map(Into::into).collect(),
            },
            ItemKind::Request(req) => FfiItemKind::Request {
                request: req.into(),
            },
            ItemKind::Notice { level, text, .. } => {
                let level = match level {
                    NoticeLevel::Info => "info",
                    NoticeLevel::Warning => "warning",
                    NoticeLevel::Error => "error",
                }
                .to_owned();
                FfiItemKind::Notice { level, text }
            }
            ItemKind::TurnEnd {
                stop_reason,
                usage,
                duration_ms,
                run,
            } => {
                let stop_reason = match stop_reason {
                    StopReason::EndTurn => "end_turn",
                    StopReason::Cancelled => "cancelled",
                    StopReason::MaxTokens => "max_tokens",
                    StopReason::Refusal => "refusal",
                    StopReason::Error => "error",
                }
                .to_owned();
                FfiItemKind::TurnEnd {
                    stop_reason,
                    duration_ms,
                    usage: usage.map(Into::into),
                    run: run.into(),
                }
            }
        };
        Self {
            id: v.id,
            ordinal: v.ordinal,
            ts: v.ts,
            turn_id: v.turn_id,
            kind,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiQueuedMessage {
    pub id: String,
    pub text: String,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiThreadUsage {
    pub last_turn: Option<FfiTokenUsage>,
    pub total: Option<FfiTokenUsage>,
    pub rate_limits: Vec<FfiRateLimit>,
}

impl From<ThreadUsage> for FfiThreadUsage {
    fn from(v: ThreadUsage) -> Self {
        Self {
            last_turn: v.last_turn.map(Into::into),
            total: v.total.map(Into::into),
            rate_limits: v.rate_limits.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiSideAnswer {
    pub id: String,
    pub ts: i64,
    pub question: String,
    pub answer: String,
}

impl From<SideAnswer> for FfiSideAnswer {
    fn from(v: SideAnswer) -> Self {
        Self {
            id: v.id,
            ts: v.ts,
            question: v.question,
            answer: v.answer,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiRestoredDraft {
    pub text: String,
    pub files: Vec<String>,
}

pub fn content_blocks_to_restored_draft(blocks: Vec<ContentBlock>) -> FfiRestoredDraft {
    let mut texts = Vec::new();
    let mut files = Vec::new();
    for block in blocks {
        match block {
            ContentBlock::Text { text } if !text.is_empty() => texts.push(text),
            ContentBlock::File { path, .. } if !path.is_empty() => files.push(path),
            _ => {}
        }
    }
    FfiRestoredDraft {
        text: texts.join("\n"),
        files,
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiThreadTimeline {
    pub thread: FfiThreadSummary,
    pub items: Vec<FfiTimelineItem>,
    pub has_more: bool,
    pub seq: u64,
    pub options: Vec<FfiConfigOption>,
    pub commands: Vec<FfiSlashCommand>,
    pub usage: FfiThreadUsage,
    pub queue: Vec<FfiQueuedMessage>,
    pub side_answers: Vec<FfiSideAnswer>,
}

impl From<ThreadTimeline> for FfiThreadTimeline {
    fn from(v: ThreadTimeline) -> Self {
        let queue = v
            .queue
            .into_iter()
            .map(|q| {
                let text = q
                    .content
                    .into_iter()
                    .filter_map(|c| match c {
                        ContentBlock::Text { text } => Some(text),
                        _ => None,
                    })
                    .collect::<Vec<_>>()
                    .join("\n");
                FfiQueuedMessage { id: q.id, text }
            })
            .collect();
        Self {
            thread: v.thread.into(),
            items: v.items.into_iter().map(Into::into).collect(),
            has_more: v.has_more,
            seq: v.seq,
            options: v.options.into_iter().map(Into::into).collect(),
            commands: v.commands.into_iter().map(Into::into).collect(),
            usage: v.usage.into(),
            queue,
            side_answers: v.side_answers.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum FfiAlertKind {
    Completed,
    NeedsInput,
    Failed,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiLocalAlert {
    pub kind: FfiAlertKind,
    pub thread_id: String,
    pub title: String,
    pub agent_id: String,
}

impl From<LocalAlert> for FfiLocalAlert {
    fn from(v: LocalAlert) -> Self {
        let kind = match v.kind {
            AlertKind::Completed => FfiAlertKind::Completed,
            AlertKind::NeedsInput => FfiAlertKind::NeedsInput,
            AlertKind::Failed => FfiAlertKind::Failed,
        };
        Self {
            kind,
            thread_id: v.thread_id,
            title: v.title,
            agent_id: v.agent_id,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiSearchHit {
    pub thread: FfiThreadSummary,
    pub item_id: Option<String>,
    pub snippet: String,
}

impl From<SearchHit> for FfiSearchHit {
    fn from(v: SearchHit) -> Self {
        Self {
            thread: v.thread.into(),
            item_id: v.item_id,
            snippet: v.snippet,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiGitFileChange {
    pub path: String,
    pub status: String,
    pub additions: Option<u32>,
    pub deletions: Option<u32>,
}

impl From<GitFileChange> for FfiGitFileChange {
    fn from(v: GitFileChange) -> Self {
        Self {
            path: v.path,
            status: v.status,
            additions: v.additions,
            deletions: v.deletions,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiGitStatus {
    pub is_repo: bool,
    pub root: Option<String>,
    pub branch: Option<String>,
    pub dirty: bool,
    pub files: Vec<FfiGitFileChange>,
}

impl From<GitStatusResult> for FfiGitStatus {
    fn from(v: GitStatusResult) -> Self {
        Self {
            is_repo: v.is_repo,
            root: v.root,
            branch: v.branch,
            dirty: v.dirty,
            files: v.files.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiGitDiff {
    pub path: String,
    pub old_text: Option<String>,
    pub new_text: Option<String>,
    pub diff: Option<String>,
    pub binary: bool,
    pub truncated: bool,
}

impl From<GitDiffResult> for FfiGitDiff {
    fn from(v: GitDiffResult) -> Self {
        Self {
            path: v.path,
            old_text: v.old_text,
            new_text: v.new_text,
            diff: v.diff,
            binary: v.binary,
            truncated: v.truncated,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiFilePreview {
    pub path: String,
    pub size_bytes: u64,
    pub kind: String,
    pub text: Option<String>,
    pub language: Option<String>,
    pub truncated: bool,
    pub mime_type: Option<String>,
    pub base64: Option<String>,
    pub unsupported_reason: Option<String>,
}

impl From<WorkspaceFileResult> for FfiFilePreview {
    fn from(v: WorkspaceFileResult) -> Self {
        match v.content {
            FilePreviewContent::Text {
                text,
                language,
                truncated,
            } => Self {
                path: v.path,
                size_bytes: v.size_bytes,
                kind: "text".into(),
                text: Some(text),
                language,
                truncated,
                mime_type: None,
                base64: None,
                unsupported_reason: None,
            },
            FilePreviewContent::Image { mime_type, base64 } => Self {
                path: v.path,
                size_bytes: v.size_bytes,
                kind: "image".into(),
                text: None,
                language: None,
                truncated: false,
                mime_type: Some(mime_type),
                base64: Some(base64),
                unsupported_reason: None,
            },
            FilePreviewContent::Pdf {} => Self {
                path: v.path,
                size_bytes: v.size_bytes,
                kind: "pdf".into(),
                text: None,
                language: None,
                truncated: false,
                mime_type: Some("application/pdf".into()),
                base64: None,
                unsupported_reason: None,
            },
            FilePreviewContent::Directory {} => Self {
                path: v.path,
                size_bytes: v.size_bytes,
                kind: "directory".into(),
                text: None,
                language: None,
                truncated: false,
                mime_type: None,
                base64: None,
                unsupported_reason: None,
            },
            FilePreviewContent::Unsupported { reason } => Self {
                path: v.path,
                size_bytes: v.size_bytes,
                kind: "unsupported".into(),
                text: None,
                language: None,
                truncated: false,
                mime_type: None,
                base64: None,
                unsupported_reason: Some(reason),
            },
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiVoiceStatus {
    pub ready: bool,
    pub mode: String,
    pub model_name: String,
    pub cleanup: bool,
}

impl From<VoiceStatus> for FfiVoiceStatus {
    fn from(v: VoiceStatus) -> Self {
        Self {
            ready: v.ready,
            mode: v.mode,
            model_name: v.model_name,
            cleanup: v.cleanup,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiRawEntry {
    pub ts: i64,
    pub direction: String,
    pub text: String,
}

impl From<RawEntry> for FfiRawEntry {
    fn from(v: RawEntry) -> Self {
        let direction = match v.direction {
            RawDirection::Sent => "sent",
            RawDirection::Received => "received",
            RawDirection::Stderr => "stderr",
            RawDirection::Spawn => "spawn",
        }
        .to_owned();
        Self {
            ts: v.ts,
            direction,
            text: v.text,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiFsEntry {
    pub name: String,
    pub path: String,
    pub is_dir: bool,
}

impl From<FsEntry> for FfiFsEntry {
    fn from(v: FsEntry) -> Self {
        Self {
            name: v.name,
            path: v.path,
            is_dir: v.is_dir,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiFsList {
    pub path: String,
    pub parent: Option<String>,
    pub entries: Vec<FfiFsEntry>,
}

impl From<FsListResult> for FfiFsList {
    fn from(v: FsListResult) -> Self {
        Self {
            path: v.path,
            parent: v.parent,
            entries: v.entries.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiRewindFilesResult {
    pub can_rewind: bool,
    pub dry_run: bool,
    pub error: Option<String>,
    pub files_changed: Vec<String>,
    pub insertions: Option<u64>,
    pub deletions: Option<u64>,
    pub skipped_links: u64,
}

impl From<RewindFilesResult> for FfiRewindFilesResult {
    fn from(v: RewindFilesResult) -> Self {
        Self {
            can_rewind: v.can_rewind,
            dry_run: v.dry_run,
            error: v.error,
            files_changed: v.files_changed,
            insertions: v.insertions,
            deletions: v.deletions,
            skipped_links: v.skipped_links,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiThreadFindMatch {
    pub item_id: String,
    pub ordinal: u64,
    pub count: u32,
}

impl From<ThreadFindMatch> for FfiThreadFindMatch {
    fn from(v: ThreadFindMatch) -> Self {
        Self {
            item_id: v.item_id,
            ordinal: v.ordinal,
            count: v.count,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiRemoteDevice {
    pub id: String,
    pub name: String,
    pub manage_host: bool,
    pub created_at: i64,
    pub last_seen_at: Option<i64>,
    pub current: bool,
}

impl From<RemoteDevice> for FfiRemoteDevice {
    fn from(v: RemoteDevice) -> Self {
        Self {
            id: v.id,
            name: v.name,
            manage_host: v.manage_host,
            created_at: v.created_at,
            last_seen_at: v.last_seen_at,
            current: v.current,
        }
    }
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiRemoteStatus {
    pub enabled: bool,
    pub port: u16,
    pub external_url: Option<String>,
    pub lan_url: Option<String>,
    pub devices: Vec<FfiRemoteDevice>,
}

impl From<RemoteStatus> for FfiRemoteStatus {
    fn from(v: RemoteStatus) -> Self {
        Self {
            enabled: v.enabled,
            port: v.port,
            external_url: v.external_url,
            lan_url: v.lan_url,
            devices: v.devices.into_iter().map(Into::into).collect(),
        }
    }
}

#[derive(Debug, Clone, uniffi::Enum)]
pub enum FfiMessageEditAction {
    Rollback { turn_id: String },
    Fork { turn_id: String },
    NewThread,
}

#[derive(Debug, Clone, uniffi::Record)]
pub struct FfiMessageEditEntry {
    pub item_id: String,
    pub action: FfiMessageEditAction,
}

pub fn build_content_blocks(
    text: String,
    files: Vec<String>,
    images: Vec<FfiImageAttachment>,
) -> Vec<ContentBlock> {
    let mut blocks = Vec::with_capacity(1 + files.len() + images.len());
    if !text.is_empty() {
        blocks.push(ContentBlock::Text { text });
    }
    for path in files {
        blocks.push(ContentBlock::File { path, name: None });
    }
    for img in images {
        blocks.push(ContentBlock::Image {
            mime_type: img.mime_type,
            data: Some(img.base64_data),
            uri: None,
        });
    }
    blocks
}

pub fn map_to_btree(map: HashMap<String, String>) -> std::collections::BTreeMap<String, String> {
    map.into_iter().collect()
}
