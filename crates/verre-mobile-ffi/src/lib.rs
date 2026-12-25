use std::{collections::HashMap, sync::Arc};

use tokio::sync::broadcast::error::RecvError;
use verre_client::{
    encode_pcm16_le_bytes_to_wav_base64, new_client_message_id, new_proposed_session,
    parse_pairing_input, ClientNotification, HttpClient, RemoteClient, ServerUrl,
};
use verre_proto::{
    rpc::{
        AgentMentionsParams, AgentOptionsParams, FsFindParams, ProjectArchiveParams,
        ProjectUpdateParams, SearchParams, ThreadFindParams, ThreadForkParams, ThreadRespondParams,
        ThreadRewindFilesParams, ThreadRollbackParams, ThreadSendParams, ThreadSetOptionParams,
        ThreadSideQuestionParams, ThreadStartParams, ThreadUpdateParams, ThreadsListParams,
        VoiceCleanupParams, VoiceTranscribeParams,
    },
    RequestResolution,
};

pub mod helpers;
pub mod types;

pub use types::*;

uniffi::setup_scaffolding!();

#[uniffi::export(callback_interface)]
pub trait FfiClientListener: Send + Sync {
    fn on_connection_changed(&self, state: FfiConnectionState);
    fn on_app_info(&self, info: FfiAppInfo);
    fn on_agents_updated(&self, agents: Vec<FfiAgentInfo>);
    fn on_agent_options_invalidated(&self, agent_id: String);
    fn on_projects_updated(&self, projects: Vec<FfiProject>);
    fn on_threads_updated(&self, threads: Vec<FfiThreadSummary>);
    fn on_timeline_updated(&self, snapshot: FfiThreadTimeline);
    fn on_alert(&self, alert: FfiLocalAlert);
}

#[uniffi::export]
pub fn parse_pairing_link(input: String) -> Result<FfiPairingInput, FfiError> {
    parse_pairing_input(&input)
        .map(Into::into)
        .map_err(Into::into)
}

#[uniffi::export]
pub fn generate_proposed_session() -> Result<String, FfiError> {
    new_proposed_session().map_err(Into::into)
}

#[uniffi::export]
pub fn generate_client_message_id() -> Result<String, FfiError> {
    new_client_message_id().map_err(Into::into)
}

#[uniffi::export]
pub fn is_native_fork_turn(turn_id: Option<String>) -> bool {
    helpers::is_native_fork_turn_id(turn_id.as_deref())
}

#[uniffi::export]
pub fn extract_side_question(text: String) -> Option<String> {
    helpers::side_question_of_text(&text)
}

#[uniffi::export]
pub fn format_resume_command(template: Vec<String>, native_id: String) -> Option<String> {
    helpers::format_resume_command(&template, &native_id)
}

#[uniffi::export(async_runtime = "tokio")]
pub async fn probe_server_health(server_url: String) -> Result<FfiHealthInfo, FfiError> {
    let url = ServerUrl::parse(&server_url)?;
    let http = HttpClient::new()?;
    let info = http.health(&url).await?;
    Ok(info.into())
}

#[uniffi::export(async_runtime = "tokio")]
pub async fn pair_with_server(
    server_url: String,
    code: String,
    device_name: String,
    proposed_session: Option<String>,
) -> Result<FfiAuthSession, FfiError> {
    let url = ServerUrl::parse(&server_url)?;
    let http = HttpClient::new()?;
    let session = http
        .pair(&url, &code, &device_name, proposed_session.as_deref())
        .await?;
    Ok(session.into())
}

#[uniffi::export(async_runtime = "tokio")]
pub async fn verify_server_session(
    server_url: String,
    session_token: String,
) -> Result<bool, FfiError> {
    let url = ServerUrl::parse(&server_url)?;
    let http = HttpClient::new()?;
    match http.check_session(&url, &session_token).await {
        Ok(check) => Ok(check.authenticated),
        Err(verre_client::ClientError::Unauthorized(_)) => Ok(false),
        Err(other) => Err(other.into()),
    }
}

#[derive(uniffi::Object)]
pub struct VerreMobileClient {
    inner: Arc<RemoteClient>,
    runtime: Arc<tokio::runtime::Runtime>,
}

#[uniffi::export(async_runtime = "tokio")]
impl VerreMobileClient {
    #[uniffi::constructor]
    pub fn connect(
        server_url: String,
        session_token: String,
        client_name: String,
        listener: Box<dyn FfiClientListener>,
    ) -> Result<Arc<Self>, FfiError> {
        let url = ServerUrl::parse(&server_url)?;
        let runtime = Arc::new(
            tokio::runtime::Builder::new_multi_thread()
                .worker_threads(2)
                .thread_name("verre-client")
                .enable_all()
                .build()
                .map_err(|err| FfiError::Other {
                    detail: format!("failed to start runtime: {err}"),
                })?,
        );
        let _guard = runtime.enter();
        let inner = RemoteClient::connect(url, session_token, client_name)?;
        let mut rx = inner.subscribe();
        let client_ref = inner.clone();

        runtime.spawn(async move {
            loop {
                match rx.recv().await {
                    Ok(ClientNotification::Connection(state)) => {
                        let initial_connect = matches!(
                            state,
                            verre_client::ConnectionState::Connected { reconnected: false }
                        );
                        listener.on_connection_changed(state.into());
                        if initial_connect {
                            let c = client_ref.clone();
                            tokio::spawn(async move {
                                c.refresh_all().await;
                            });
                        }
                    }
                    Ok(ClientNotification::AppInfo(info)) => {
                        listener.on_app_info(info.into());
                    }
                    Ok(ClientNotification::AgentsUpdated) => {
                        let agents: Vec<FfiAgentInfo> = client_ref
                            .store()
                            .read()
                            .unwrap()
                            .agents
                            .iter()
                            .cloned()
                            .map(Into::into)
                            .collect();
                        listener.on_agents_updated(agents);
                    }
                    Ok(ClientNotification::AgentOptionsInvalidated { agent_id }) => {
                        listener.on_agent_options_invalidated(agent_id);
                    }
                    Ok(ClientNotification::ProjectsUpdated) => {
                        let projects: Vec<FfiProject> = client_ref
                            .store()
                            .read()
                            .unwrap()
                            .projects
                            .iter()
                            .cloned()
                            .map(Into::into)
                            .collect();
                        listener.on_projects_updated(projects);
                    }
                    Ok(ClientNotification::ThreadsUpdated) => {
                        let threads: Vec<FfiThreadSummary> = client_ref
                            .store()
                            .read()
                            .unwrap()
                            .sorted_threads()
                            .into_iter()
                            .map(Into::into)
                            .collect();
                        listener.on_threads_updated(threads);
                    }
                    Ok(ClientNotification::TimelineUpdated { thread_id }) => {
                        if let Some(snapshot) = client_ref.timeline_snapshot(&thread_id) {
                            listener.on_timeline_updated(snapshot.into());
                        }
                    }
                    Ok(ClientNotification::Alert(alert)) => {
                        listener.on_alert(alert.into());
                    }
                    Err(RecvError::Lagged(_)) => {
                        let c = client_ref.clone();
                        tokio::spawn(async move {
                            c.refresh_all().await;
                        });
                    }
                    Err(RecvError::Closed) => break,
                }
            }
        });

        Ok(Arc::new(Self { inner, runtime }))
    }

    pub fn set_visible(&self, visible: bool) {
        self.inner.set_visible(visible);
    }

    pub fn probe_connection(&self, reset_backoff: bool) {
        self.inner.probe_connection(reset_backoff);
    }

    pub fn disconnect(&self) {
        self.inner.disconnect();
    }

    pub fn connection_state(&self) -> FfiConnectionState {
        self.inner.connection_state().into()
    }

    pub fn current_threads(&self) -> Vec<FfiThreadSummary> {
        self.inner
            .store()
            .read()
            .unwrap()
            .sorted_threads()
            .into_iter()
            .map(Into::into)
            .collect()
    }

    pub fn current_projects(&self) -> Vec<FfiProject> {
        self.inner
            .store()
            .read()
            .unwrap()
            .projects
            .iter()
            .cloned()
            .map(Into::into)
            .collect()
    }

    pub fn current_agents(&self) -> Vec<FfiAgentInfo> {
        self.inner
            .store()
            .read()
            .unwrap()
            .agents
            .iter()
            .cloned()
            .map(Into::into)
            .collect()
    }

    pub fn timeline_snapshot(&self, thread_id: String) -> Option<FfiThreadTimeline> {
        self.inner.timeline_snapshot(&thread_id).map(Into::into)
    }

    pub async fn refresh_all(&self) {
        let inner = self.inner.clone();
        let _ = self
            .runtime
            .spawn(async move { inner.refresh_all().await })
            .await;
    }

    pub async fn refresh_agents(&self) -> Result<Vec<FfiAgentInfo>, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.agents_refresh().await })
            .await
            .map_err(join_err)??;
        Ok(res.agents.into_iter().map(Into::into).collect())
    }

    pub async fn list_threads(
        &self,
        project_path: Option<String>,
        include_archived: bool,
        include_children: bool,
        parent_id: Option<String>,
        limit: Option<u32>,
        cursor: Option<String>,
    ) -> Result<FfiThreadsPage, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .threads_list(ThreadsListParams {
                        project_path,
                        parent_id,
                        include_archived: Some(include_archived),
                        include_children: Some(include_children),
                        limit,
                        cursor,
                        ..Default::default()
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(FfiThreadsPage {
            threads: res.threads.into_iter().map(Into::into).collect(),
            next_cursor: res.next_cursor,
        })
    }

    pub async fn open_thread(
        &self,
        thread_id: String,
        limit: Option<u32>,
    ) -> Result<FfiThreadTimeline, FfiError> {
        let inner = self.inner.clone();
        let id = thread_id.clone();
        self.runtime
            .spawn(async move { inner.threads_open(id, limit).await })
            .await
            .map_err(join_err)??;
        self.inner
            .timeline_snapshot(&thread_id)
            .map(Into::into)
            .ok_or_else(|| FfiError::Other {
                detail: "timeline missing after open".into(),
            })
    }

    pub async fn close_thread(&self, thread_id: String) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move { inner.threads_close(thread_id).await })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn fetch_thread_item(
        &self,
        thread_id: String,
        item_id: String,
    ) -> Result<FfiTimelineItem, FfiError> {
        let inner = self.inner.clone();
        let item = self
            .runtime
            .spawn(async move { inner.threads_item(thread_id, item_id).await })
            .await
            .map_err(join_err)??;
        Ok(item.into())
    }

    pub async fn attach_thread(&self, thread_id: String) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move { inner.threads_attach(thread_id).await })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn clear_side_answers(&self, thread_id: String) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move { inner.threads_clear_side_answers(thread_id).await })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn load_older_items(
        &self,
        thread_id: String,
        limit: Option<u32>,
    ) -> Result<bool, FfiError> {
        let inner = self.inner.clone();
        let page = self
            .runtime
            .spawn(async move { inner.threads_load_older(thread_id, limit).await })
            .await
            .map_err(join_err)??;
        Ok(page.has_more)
    }

    #[allow(clippy::too_many_arguments)]
    pub async fn start_thread(
        &self,
        agent_id: String,
        cwd: String,
        text: String,
        files: Vec<String>,
        images: Vec<FfiImageAttachment>,
        options: HashMap<String, String>,
        client_message_id: Option<String>,
        recover_only: bool,
    ) -> Result<FfiThreadSummary, FfiError> {
        let inner = self.inner.clone();
        let summary = self
            .runtime
            .spawn(async move {
                inner
                    .threads_start(ThreadStartParams {
                        agent_id,
                        cwd,
                        content: build_content_blocks(text, files, images),
                        options: map_to_btree(options),
                        client_message_id,
                        recover_only: recover_only.then_some(true),
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(summary.into())
    }

    pub async fn send_message(
        &self,
        thread_id: String,
        text: String,
        files: Vec<String>,
        images: Vec<FfiImageAttachment>,
        client_message_id: Option<String>,
        recover_only: bool,
    ) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move {
                inner
                    .threads_send(ThreadSendParams {
                        thread_id,
                        content: build_content_blocks(text, files, images),
                        client_message_id,
                        recover_only: recover_only.then_some(true),
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn cancel_send(&self, client_message_id: String) -> Result<bool, FfiError> {
        let inner = self.inner.clone();
        let cancelled = self
            .runtime
            .spawn(async move { inner.threads_cancel_send(client_message_id).await })
            .await
            .map_err(join_err)??;
        Ok(cancelled)
    }

    pub async fn cancel_queued(
        &self,
        thread_id: String,
        queue_id: String,
    ) -> Result<FfiRestoredDraft, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.threads_cancel_queued(thread_id, queue_id).await })
            .await
            .map_err(join_err)??;
        let blocks = res.cancelled.map(|c| c.content).unwrap_or_default();
        Ok(content_blocks_to_restored_draft(blocks))
    }

    pub async fn interrupt_thread(
        &self,
        thread_id: String,
        queued_ids: Vec<String>,
    ) -> Result<FfiRestoredDraft, FfiError> {
        let inner = self.inner.clone();
        let restored = self
            .runtime
            .spawn(async move {
                let mut blocks = Vec::new();
                for qid in queued_ids {
                    if let Ok(res) = inner.threads_cancel_queued(thread_id.clone(), qid).await {
                        if let Some(cancelled) = res.cancelled {
                            blocks.extend(cancelled.content);
                        }
                    }
                }
                inner.threads_interrupt(thread_id).await?;
                Ok::<_, verre_client::ClientError>(blocks)
            })
            .await
            .map_err(join_err)??;
        Ok(content_blocks_to_restored_draft(restored))
    }

    pub async fn set_thread_option(
        &self,
        thread_id: String,
        option_id: String,
        value: String,
    ) -> Result<Vec<FfiConfigOption>, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .threads_set_option(ThreadSetOptionParams {
                        thread_id,
                        option_id,
                        value,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.options.into_iter().map(Into::into).collect())
    }

    pub async fn respond_permission(
        &self,
        thread_id: String,
        request_id: String,
        option_id: String,
    ) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move {
                inner
                    .threads_respond(ThreadRespondParams {
                        thread_id,
                        request_id,
                        resolution: RequestResolution::Selected { option_id },
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn respond_questions(
        &self,
        thread_id: String,
        request_id: String,
        answers: HashMap<String, Vec<String>>,
    ) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move {
                inner
                    .threads_respond(ThreadRespondParams {
                        thread_id,
                        request_id,
                        resolution: RequestResolution::Answered {
                            answers: answers.into_iter().collect(),
                        },
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn cancel_request(
        &self,
        thread_id: String,
        request_id: String,
    ) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move {
                inner
                    .threads_respond(ThreadRespondParams {
                        thread_id,
                        request_id,
                        resolution: RequestResolution::Cancelled,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn update_thread(
        &self,
        thread_id: String,
        title: Option<String>,
        archived: Option<bool>,
        pinned: Option<bool>,
    ) -> Result<FfiThreadSummary, FfiError> {
        let inner = self.inner.clone();
        let summary = self
            .runtime
            .spawn(async move {
                inner
                    .threads_update(ThreadUpdateParams {
                        thread_id,
                        title,
                        archived,
                        pinned,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(summary.into())
    }

    pub async fn acknowledge_failure(
        &self,
        thread_id: String,
        failure_id: String,
    ) -> Result<FfiThreadSummary, FfiError> {
        let inner = self.inner.clone();
        let summary = self
            .runtime
            .spawn(async move {
                inner
                    .threads_acknowledge_failure(thread_id, failure_id)
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(summary.into())
    }

    pub async fn detach_thread(&self, thread_id: String, force: bool) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move { inner.threads_detach(thread_id, force).await })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn fork_thread(
        &self,
        thread_id: String,
        turn_id: Option<String>,
    ) -> Result<FfiThreadSummary, FfiError> {
        let inner = self.inner.clone();
        let summary = self
            .runtime
            .spawn(async move {
                inner
                    .threads_fork(ThreadForkParams { thread_id, turn_id })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(summary.into())
    }

    pub async fn rollback_thread(
        &self,
        thread_id: String,
        before_turn_id: String,
        last_seen_user_message_id: String,
        allow_background_release: bool,
    ) -> Result<FfiThreadTimeline, FfiError> {
        let inner = self.inner.clone();
        let id = thread_id.clone();
        self.runtime
            .spawn(async move {
                inner
                    .threads_rollback(ThreadRollbackParams {
                        thread_id: id,
                        before_turn_id,
                        last_seen_user_message_id,
                        allow_background_release: allow_background_release.then_some(true),
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        self.inner
            .timeline_snapshot(&thread_id)
            .map(Into::into)
            .ok_or_else(|| FfiError::Other {
                detail: "timeline missing after rollback".into(),
            })
    }

    pub async fn rewind_files(
        &self,
        thread_id: String,
        user_message_id: String,
        dry_run: bool,
    ) -> Result<FfiRewindFilesResult, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .threads_rewind_files(ThreadRewindFilesParams {
                        thread_id,
                        user_message_id,
                        dry_run,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.into())
    }

    pub async fn ask_side_question(
        &self,
        thread_id: String,
        question: String,
    ) -> Result<String, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .threads_side_question(ThreadSideQuestionParams {
                        thread_id,
                        question,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.answer)
    }

    pub async fn find_in_thread(
        &self,
        thread_id: String,
        query: String,
    ) -> Result<Vec<FfiThreadFindMatch>, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .threads_find(ThreadFindParams { thread_id, query })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.matches.into_iter().map(Into::into).collect())
    }

    pub fn resolve_message_edits(
        &self,
        thread_id: String,
        can_rollback: bool,
        can_fork_at_turn: bool,
    ) -> Vec<FfiMessageEditEntry> {
        let Some(tl) = self.inner.timeline_snapshot(&thread_id) else {
            return Vec::new();
        };
        let last_user_id = tl.items.iter().rev().find_map(|item| {
            matches!(item.kind, verre_proto::ItemKind::UserMessage { .. }).then(|| item.id.as_str())
        });
        helpers::resolve_message_edit_entries(
            &tl.items,
            tl.has_more,
            can_rollback,
            can_fork_at_turn,
            last_user_id,
        )
    }

    pub fn export_thread_markdown(&self, thread_id: String, agent_name: String) -> Option<String> {
        let tl = self.inner.timeline_snapshot(&thread_id)?;
        Some(helpers::format_thread_as_markdown(&tl, &agent_name))
    }

    pub async fn export_thread_markdown_full(
        &self,
        thread_id: String,
        agent_name: String,
    ) -> Result<String, FfiError> {
        if let Some(tl) = self.inner.timeline_snapshot(&thread_id) {
            return Ok(helpers::format_thread_as_markdown(&tl, &agent_name));
        }
        let inner = self.inner.clone();
        let open = self
            .runtime
            .spawn(async move {
                inner
                    .threads_open_with_options(thread_id, Some(500), Some(false))
                    .await
            })
            .await
            .map_err(join_err)??;
        let tl = verre_client::ThreadTimeline::from_open(open);
        Ok(helpers::format_thread_as_markdown(&tl, &agent_name))
    }

    pub async fn delete_thread_preview(&self, thread_id: String) -> Result<Vec<String>, FfiError> {
        let inner = self.inner.clone();
        let ids = self
            .runtime
            .spawn(async move { inner.threads_delete_preview(thread_id).await })
            .await
            .map_err(join_err)??;
        Ok(ids)
    }

    pub async fn delete_thread(
        &self,
        thread_id: String,
        child_ids: Vec<String>,
    ) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move { inner.threads_delete(thread_id, child_ids).await })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn raw_log(
        &self,
        thread_id: String,
        limit: Option<u32>,
    ) -> Result<Vec<FfiRawEntry>, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.threads_raw(thread_id, limit).await })
            .await
            .map_err(join_err)??;
        Ok(res.entries.into_iter().map(Into::into).collect())
    }

    pub async fn search_threads(
        &self,
        query: String,
        limit: Option<u32>,
    ) -> Result<Vec<FfiSearchHit>, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .search_threads(SearchParams {
                        query,
                        limit,
                        include_hidden: Some(false),
                        include_internal: Some(false),
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.hits.into_iter().map(Into::into).collect())
    }

    pub async fn agent_options(
        &self,
        agent_id: String,
        cwd: Option<String>,
        selected: HashMap<String, String>,
        prepare: bool,
    ) -> Result<FfiAgentOptions, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .agents_options(AgentOptionsParams {
                        agent_id,
                        cwd,
                        selected: (!selected.is_empty()).then(|| map_to_btree(selected)),
                        prepare: prepare.then_some(true),
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(FfiAgentOptions {
            options: res.options.into_iter().map(Into::into).collect(),
            commands: res.commands.into_iter().map(Into::into).collect(),
            needs_session: res.needs_session,
        })
    }

    pub async fn agent_mentions(
        &self,
        agent_id: String,
        cwd: String,
    ) -> Result<Vec<FfiMentionTarget>, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .agents_mentions(AgentMentionsParams { agent_id, cwd })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.targets.into_iter().map(Into::into).collect())
    }

    pub async fn list_directory(&self, path: Option<String>) -> Result<FfiFsList, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.fs_list(path).await })
            .await
            .map_err(join_err)??;
        Ok(res.into())
    }

    pub async fn find_files(
        &self,
        cwd: String,
        query: String,
        limit: Option<u32>,
    ) -> Result<Vec<String>, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.fs_find(FsFindParams { cwd, query, limit }).await })
            .await
            .map_err(join_err)??;
        Ok(res.paths)
    }

    pub async fn git_status(&self, cwd: String) -> Result<FfiGitStatus, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.workspace_git_status(cwd).await })
            .await
            .map_err(join_err)??;
        Ok(res.into())
    }

    pub async fn git_diff(&self, cwd: String, path: String) -> Result<FfiGitDiff, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.workspace_git_diff(cwd, path).await })
            .await
            .map_err(join_err)??;
        Ok(res.into())
    }

    pub async fn read_workspace_file(
        &self,
        cwd: String,
        path: String,
    ) -> Result<FfiFilePreview, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.workspace_read_file(cwd, path).await })
            .await
            .map_err(join_err)??;
        Ok(res.into())
    }

    pub async fn fetch_workspace_pdf(
        &self,
        cwd: String,
        path: String,
    ) -> Result<Vec<u8>, FfiError> {
        let inner = self.inner.clone();
        let bytes = self
            .runtime
            .spawn(async move { inner.workspace_fetch_pdf(&cwd, &path).await })
            .await
            .map_err(join_err)??;
        Ok(bytes)
    }

    pub async fn voice_status(&self) -> Result<FfiVoiceStatus, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.voice_status().await })
            .await
            .map_err(join_err)??;
        Ok(res.into())
    }

    pub async fn voice_warmup(&self, context_terms: Option<Vec<String>>) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move { inner.voice_warmup(context_terms).await })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn voice_transcribe_pcm16(
        &self,
        pcm16_le_bytes: Vec<u8>,
        language: Option<String>,
        context_terms: Option<Vec<String>>,
    ) -> Result<String, FfiError> {
        let audio_base64 = encode_pcm16_le_bytes_to_wav_base64(&pcm16_le_bytes)?;
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .voice_transcribe(VoiceTranscribeParams {
                        audio_base64,
                        language,
                        context_terms,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.text)
    }

    pub async fn voice_cleanup(
        &self,
        text: String,
        context_terms: Option<Vec<String>>,
    ) -> Result<String, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .voice_cleanup(VoiceCleanupParams {
                        text,
                        context_terms,
                        mode: None,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.text)
    }

    pub async fn remote_status(&self) -> Result<FfiRemoteStatus, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.remote_status().await })
            .await
            .map_err(join_err)??;
        Ok(res.into())
    }

    pub async fn remote_revoke_device(
        &self,
        device_id: String,
    ) -> Result<FfiRemoteStatus, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move { inner.remote_revoke_device(device_id).await })
            .await
            .map_err(join_err)??;
        Ok(res.into())
    }

    pub async fn remote_revoke_self(&self) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move {
                let status = inner.remote_status().await?;
                if let Some(current) = status.devices.into_iter().find(|d| d.current) {
                    inner.remote_revoke_device(current.id).await?;
                }
                Ok::<(), verre_client::ClientError>(())
            })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn archive_project_threads(&self, path: String) -> Result<u32, FfiError> {
        let inner = self.inner.clone();
        let res = self
            .runtime
            .spawn(async move {
                inner
                    .projects_archive_threads(ProjectArchiveParams {
                        path,
                        thread_ids: None,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(res.archived_count)
    }

    pub async fn add_project(&self, path: String) -> Result<FfiProject, FfiError> {
        let inner = self.inner.clone();
        let proj = self
            .runtime
            .spawn(async move { inner.projects_add(path).await })
            .await
            .map_err(join_err)??;
        Ok(proj.into())
    }

    pub async fn remove_project(&self, path: String) -> Result<(), FfiError> {
        let inner = self.inner.clone();
        self.runtime
            .spawn(async move { inner.projects_remove(path).await })
            .await
            .map_err(join_err)??;
        Ok(())
    }

    pub async fn update_project(
        &self,
        path: String,
        name: Option<String>,
        pinned: Option<bool>,
        hidden: Option<bool>,
    ) -> Result<FfiProject, FfiError> {
        let inner = self.inner.clone();
        let proj = self
            .runtime
            .spawn(async move {
                inner
                    .projects_update(ProjectUpdateParams {
                        path,
                        name,
                        pinned,
                        hidden,
                    })
                    .await
            })
            .await
            .map_err(join_err)??;
        Ok(proj.into())
    }
}

fn join_err(err: tokio::task::JoinError) -> FfiError {
    FfiError::Other {
        detail: format!("task failed: {err}"),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn pairing_link_and_id_generators_work() {
        let parsed = parse_pairing_link("192.168.1.42:47600/#pair=abcd1234".into()).unwrap();
        assert_eq!(parsed.origin, "http://192.168.1.42:47600");
        assert!(!parsed.is_https);
        assert_eq!(parsed.code.as_deref(), Some("abcd1234"));

        let session = generate_proposed_session().unwrap();
        assert_eq!(session.len(), 32 + 1 + 64);

        let msg_id = generate_client_message_id().unwrap();
        assert_eq!(msg_id.len(), 32);
    }
}
