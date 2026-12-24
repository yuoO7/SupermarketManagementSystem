<template>
  <div class="ai-page">
    <aside class="history-panel">
      <a-button type="primary" block class="new-chat" @click="createConversation"><PlusOutlined /> 新建对话</a-button>
      <div class="history-title">历史对话</div>
      <div class="history-list">
        <div
          v-for="conversation in sortedConversations"
          :key="conversation.id"
          class="history-item"
          :class="{ active: conversation.id === activeId }"
          @click="selectConversation(conversation.id)"
        >
          <MessageOutlined />
          <div><strong>{{ conversation.title }}</strong><small>{{ formatTime(conversation.updatedAt) }}</small></div>
          <a-popconfirm title="确定删除这条历史对话吗？" @confirm="deleteConversation(conversation.id)">
            <button class="delete-chat" title="删除对话" @click.stop><DeleteOutlined /></button>
          </a-popconfirm>
        </div>
        <a-empty v-if="!conversations.length" :image="simpleImage" description="暂无历史对话" />
      </div>
    </aside>
    <section class="ai-shell">
      <header class="ai-header">
        <div class="brand-icon"><RobotOutlined /></div>
        <div>
          <h1>AI 助手</h1>
          <p>由阿里云百炼 · qwen4-max 提供服务</p>
        </div>
        <a-button v-if="messages.length" class="clear-button" @click="clearMessages"><DeleteOutlined /> 清空会话</a-button>
      </header>

      <main ref="messagePanel" class="message-panel">
        <div v-if="!messages.length" class="welcome">
          <div class="welcome-icon"><BulbOutlined /></div>
          <h2>今天需要我帮你处理什么？</h2>
          <p>可以询问商品管理、库存分析、文案整理或日常经营问题。</p>
          <div class="suggestions">
            <button v-for="item in suggestions" :key="item" @click="send(item)">{{ item }}</button>
          </div>
        </div>

        <div v-for="message in messages" :key="message.id" class="message-row" :class="message.role">
          <div class="avatar"><UserOutlined v-if="message.role === 'user'" /><RobotOutlined v-else /></div>
          <div class="message-wrap">
            <div class="message-role">{{ message.role === 'user' ? '我' : 'AI 助手' }}</div>
            <div v-if="message.role === 'assistant'" class="message-bubble markdown-body" v-html="renderMarkdown(message.content || (message.pending ? '正在思考…' : ''))"></div>
            <div v-else class="message-bubble">{{ message.content }}</div>
          </div>
        </div>
      </main>

      <footer class="composer">
        <a-alert v-if="error" type="error" show-icon closable :message="error" @close="error = ''" />
        <a-textarea
          v-model:value="question"
          :disabled="loading"
          :auto-size="{ minRows: 2, maxRows: 6 }"
          placeholder="输入问题，Enter 发送，Shift + Enter 换行"
          @keydown="handleKeydown"
        />
        <div class="composer-actions">
          <span>查询结果会发送给百炼模型分析，进货建议仅供参考。</span>
          <a-button v-if="loading" danger @click="stop"><StopOutlined /> 停止</a-button>
          <a-button v-else type="primary" :disabled="!question.trim()" @click="send()"><SendOutlined /> 发送</a-button>
        </div>
      </footer>
    </section>
  </div>
</template>

<script lang="ts" setup>
import { computed, nextTick, reactive, ref } from 'vue';
import dayjs from 'dayjs';
import MarkdownIt from 'markdown-it';
import { filterXSS } from 'xss';
import { Empty } from 'ant-design-vue';
import { BulbOutlined, DeleteOutlined, MessageOutlined, PlusOutlined, RobotOutlined, SendOutlined, StopOutlined, UserOutlined } from '@ant-design/icons-vue';
import { useGlobSetting } from '/@/hooks/setting';
import { usePermission } from '/@/hooks/web/usePermission';
import { useUserStore } from '/@/store/modules/user';
import { getTenantId, getToken } from '/@/utils/auth';

type ChatMessage = { id: number; role: 'user' | 'assistant'; content: string; pending?: boolean };
type Conversation = { id: string; title: string; updatedAt: number; messages: ChatMessage[] };

const markdown = new MarkdownIt({ html: false, linkify: true, breaks: true }).disable('image');
const user = useUserStore().getUserInfo;
const account = user.id || user.userId;
const storageKey = account ? `supermarket-ai-conversations-v2:${getTenantId() || '0'}:${account}` : '';
const { hasPermission } = usePermission();
const suggestions = computed(() => {
  const stock = hasPermission('supermarket:inventory:list');
  const reports = hasPermission('supermarket:report:view');
  const prompts = [];
  if (stock) prompts.push('哪些商品库存不足？', '未来 7 天有哪些临期批次？');
  if (reports) prompts.push('分析近 7 天的销售趋势', '列出近 30 天的热销和滞销商品');
  if (stock && reports) prompts.push('按近 30 天销量给出一周进货建议');
  if (!prompts.length) prompts.push('如何降低超市临期库存？', '写一段会员促销通知');
  return prompts;
});
const simpleImage = Empty.PRESENTED_IMAGE_SIMPLE;
const conversations = ref<Conversation[]>(loadConversations());
const activeId = ref(conversations.value[0]?.id || '');
const activeConversation = computed(() => conversations.value.find((item) => item.id === activeId.value));
const messages = computed(() => activeConversation.value?.messages || []);
const sortedConversations = computed(() => [...conversations.value].sort((left, right) => right.updatedAt - left.updatedAt));
const question = ref('');
const loading = ref(false);
const error = ref('');
const messagePanel = ref<HTMLElement>();
let controller: AbortController | undefined;
let sequence = conversations.value.reduce((max, item) => Math.max(max, ...item.messages.map((message) => message.id), 0), 0);

function loadConversations(): Conversation[] {
  if (!storageKey) return [];
  try {
    const value = JSON.parse(localStorage.getItem(storageKey) || '[]');
    return Array.isArray(value) ? value : [];
  } catch {
    return [];
  }
}

function saveConversations() {
  if (!storageKey) return;
  const stable = conversations.value.map((item) => ({
    ...item,
    messages: item.messages.map(({ pending: _pending, ...message }) => message),
  }));
  try {
    localStorage.setItem(storageKey, JSON.stringify(stable));
  } catch {
    error.value = '浏览器存储空间不足或不可用，本次对话仅在当前页面保留。';
  }
}

function createConversation() {
  stop();
  const conversation: Conversation = { id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`, title: '新对话', updatedAt: Date.now(), messages: [] };
  conversations.value.push(conversation);
  activeId.value = conversation.id;
  error.value = '';
  saveConversations();
}

function ensureConversation() {
  if (!activeConversation.value) createConversation();
  return activeConversation.value!;
}

function selectConversation(id: string) {
  if (loading.value) stop();
  activeId.value = id;
  error.value = '';
  scrollToBottom();
}

function deleteConversation(id: string) {
  const index = conversations.value.findIndex((item) => item.id === id);
  if (index < 0) return;
  if (activeId.value === id) stop();
  conversations.value.splice(index, 1);
  if (activeId.value === id) activeId.value = sortedConversations.value[0]?.id || '';
  saveConversations();
}

function formatTime(value: number) {
  const time = dayjs(value);
  return time.isSame(dayjs(), 'day') ? time.format('HH:mm') : time.format('MM-DD');
}

function renderMarkdown(value: string) {
  return filterXSS(markdown.render(value));
}

function endpoint() {
  const { apiUrl, urlPrefix } = useGlobSetting();
  return `${apiUrl || ''}${urlPrefix || ''}/airag/chat/send`.replace(/([^:]\/)\/+/, '$1');
}

async function scrollToBottom() {
  await nextTick();
  if (messagePanel.value) messagePanel.value.scrollTop = messagePanel.value.scrollHeight;
}

function appendSseChunk(target: ChatMessage, eventName: string, rawData: string) {
  const data = rawData.trim();
  if (!data || data === '[DONE]' || eventName === 'DONE') return;
  try {
    const parsed = JSON.parse(data);
    const text = parsed.content ?? parsed.message ?? parsed.text ?? parsed.data ?? '';
    if (typeof text === 'string') target.content = parsed.replace === true ? text : target.content + text;
  } catch {
    target.content += data;
  }
}

async function consumeStream(response: Response, target: ChatMessage) {
  if (!response.body) throw new Error('浏览器未收到流式响应');
  const reader = response.body.getReader();
  const decoder = new TextDecoder('utf-8');
  let buffer = '';
  while (true) {
    const { done, value } = await reader.read();
    buffer += decoder.decode(value || new Uint8Array(), { stream: !done });
    const blocks = buffer.split(/\r?\n\r?\n/);
    buffer = blocks.pop() || '';
    for (const block of blocks) {
      let eventName = 'message';
      const data: string[] = [];
      for (const line of block.split(/\r?\n/)) {
        if (line.startsWith('event:')) eventName = line.slice(6).trim();
        if (line.startsWith('data:')) data.push(line.slice(5).trimStart());
      }
      appendSseChunk(target, eventName, data.join('\n'));
    }
    await scrollToBottom();
    if (done) break;
  }
  if (buffer.trim()) appendSseChunk(target, 'message', buffer.replace(/^data:\s?/gm, ''));
}

async function send(preset?: string) {
  const content = (preset ?? question.value).trim();
  if (!content || loading.value) return;
  const conversation = ensureConversation();
  const history = conversation.messages
    .filter((message) => !message.pending && message.content && !(message.role === 'assistant' && message.content.endsWith('AI 服务暂时无法完成回答，请稍后重试。')))
    .slice(-20)
    .map(({ role, content: messageContent }) => ({ role, content: messageContent.slice(0, 12000) }));
  question.value = '';
  error.value = '';
  messages.value.push({ id: ++sequence, role: 'user', content });
  const assistant = reactive<ChatMessage>({ id: ++sequence, role: 'assistant', content: '', pending: true });
  messages.value.push(assistant);
  if (conversation.title === '新对话') conversation.title = content.length > 22 ? `${content.slice(0, 22)}…` : content;
  conversation.updatedAt = Date.now();
  saveConversations();
  loading.value = true;
  controller = new AbortController();
  await scrollToBottom();
  try {
    const response = await fetch(endpoint(), {
      method: 'POST',
      headers: {
        Accept: 'text/event-stream',
        'Content-Type': 'application/json',
        'X-Access-Token': getToken() || '',
        'X-Tenant-Id': getTenantId() || '0',
      },
      body: JSON.stringify({ content, messages: history }),
      signal: controller.signal,
    });
    if (!response.ok) throw new Error((await response.text()) || `请求失败（${response.status}）`);
    await consumeStream(response, assistant);
    if (!assistant.content) assistant.content = '模型没有返回内容，请稍后重试。';
  } catch (e: any) {
    if (e?.name !== 'AbortError') {
      error.value = e?.message || 'AI 服务连接失败';
      if (!assistant.content) assistant.content = '暂时无法连接 AI 服务，请稍后重试。';
    }
  } finally {
    assistant.pending = false;
    conversation.updatedAt = Date.now();
    saveConversations();
    loading.value = false;
    controller = undefined;
    await scrollToBottom();
  }
}

function stop() {
  controller?.abort();
}

function clearMessages() {
  stop();
  const conversation = activeConversation.value;
  if (conversation) {
    conversation.messages.splice(0);
    conversation.title = '新对话';
    conversation.updatedAt = Date.now();
    saveConversations();
  }
  error.value = '';
}

function handleKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault();
    send();
  }
}
</script>

<style scoped lang="less">
.markdown-body :deep(table) {
  display: block;
  overflow-x: auto;
  border-collapse: collapse;
  white-space: nowrap;
}
.markdown-body :deep(th), .markdown-body :deep(td) {
  padding: 6px 10px;
  border: 1px solid #dce5f2;
}
.ai-page{display:flex;height:100%;min-height:620px;padding:20px;gap:16px;background:#f3f6fb}.history-panel{display:flex;width:250px;height:calc(100vh - 132px);min-height:580px;flex:0 0 250px;flex-direction:column;padding:16px;border:1px solid #e8edf5;border-radius:16px;background:#fff;box-shadow:0 10px 35px rgba(30,55,90,.06)}.new-chat{height:40px;border-radius:10px}.history-title{margin:20px 4px 10px;color:#929cad;font-size:12px;font-weight:600}.history-list{overflow-y:auto;flex:1}.history-item{display:flex;align-items:center;margin-bottom:5px;padding:10px 9px;gap:9px;color:#637086;border-radius:10px;cursor:pointer}.history-item:hover,.history-item.active{color:#1677ff;background:#eef6ff}.history-item>div{min-width:0;display:flex;flex:1;flex-direction:column}.history-item strong{overflow:hidden;color:inherit;font-size:13px;font-weight:500;white-space:nowrap;text-overflow:ellipsis}.history-item small{margin-top:2px;color:#a0a8b5;font-size:11px}.delete-chat{display:none;padding:3px;color:#9aa4b3;border:0;background:transparent;cursor:pointer}.history-item:hover .delete-chat{display:block}.ai-shell{display:flex;overflow:hidden;height:calc(100vh - 132px);min-height:580px;min-width:0;flex:1;flex-direction:column;border:1px solid #e8edf5;border-radius:16px;background:#fff;box-shadow:0 10px 35px rgba(30,55,90,.08)}.ai-header{display:flex;align-items:center;padding:18px 24px;border-bottom:1px solid #edf1f6;background:linear-gradient(100deg,#f7fbff,#f8f7ff)}.brand-icon,.welcome-icon{display:flex;align-items:center;justify-content:center;color:#fff;background:linear-gradient(135deg,#1677ff,#6b4ce6)}.brand-icon{width:46px;height:46px;margin-right:14px;border-radius:14px;font-size:23px}.ai-header h1{margin:0;color:#17233d;font-size:21px}.ai-header p{margin:3px 0 0;color:#7f8b9d}.clear-button{margin-left:auto}.message-panel{flex:1;overflow-y:auto;padding:28px max(24px,calc((100% - 920px)/2))}.welcome{max-width:720px;margin:70px auto;text-align:center}.welcome-icon{width:64px;height:64px;margin:0 auto 18px;border-radius:20px;font-size:30px}.welcome h2{margin:0 0 10px;font-size:25px}.welcome p{color:#8490a3}.suggestions{display:flex;flex-wrap:wrap;justify-content:center;gap:10px;margin-top:26px}.suggestions button{padding:9px 15px;color:#40516d;border:1px solid #dce5f2;border-radius:20px;background:#fff;cursor:pointer}.suggestions button:hover{color:#1677ff;border-color:#91caff;background:#f5faff}.message-row{display:flex;max-width:920px;margin:0 auto 24px;gap:12px}.message-row.user{flex-direction:row-reverse}.avatar{display:flex;width:36px;height:36px;flex:0 0 36px;align-items:center;justify-content:center;color:#1677ff;border-radius:11px;background:#eaf3ff}.user .avatar{color:#fff;background:#40516d}.message-wrap{max-width:78%}.message-role{margin:0 4px 6px;color:#8792a4;font-size:12px}.user .message-role{text-align:right}.message-bubble{padding:13px 16px;color:#28364d;border-radius:5px 15px 15px;background:#f3f6fa;line-height:1.75;white-space:pre-wrap}.user .message-bubble{color:#fff;border-radius:15px 5px 15px 15px;background:#1677ff}.markdown-body{white-space:normal}.markdown-body :deep(p:last-child){margin-bottom:0}.markdown-body :deep(pre){overflow:auto;padding:12px;border-radius:8px;background:#182333;color:#e8edf5}.markdown-body :deep(code){font-family:Consolas,monospace}.composer{padding:16px max(24px,calc((100% - 920px)/2)) 18px;border-top:1px solid #edf1f6;background:#fbfcfe}.composer :deep(.ant-alert){margin-bottom:10px}.composer :deep(textarea){padding:12px 14px;border-radius:12px;resize:none}.composer-actions{display:flex;align-items:center;justify-content:flex-end;margin-top:10px;gap:10px}.composer-actions span{margin-right:auto;color:#98a2b3;font-size:12px}@media(max-width:900px){.ai-page{padding:8px;gap:8px}.history-panel{width:190px;flex-basis:190px;padding:10px}.ai-shell,.history-panel{height:calc(100vh - 104px);border-radius:10px}}@media(max-width:650px){.history-panel{display:none}.ai-header{padding:14px}.ai-header p{display:none}.message-panel{padding:20px 14px}.welcome{margin:45px auto}.message-wrap{max-width:86%}.composer{padding:12px}.composer-actions span{display:none}}
</style>
