<template>
  <div class="eqai">
    <header class="eqai__head">
      <div class="eqai__head-main">
        <div class="eqai__logo">AI</div>
        <div>
          <span class="eqai__eyebrow"><i></i>LABSHARE · 智能助手</span>
          <h1 class="eqai__title">实验室智能助手</h1>
          <p class="eqai__sub">查设备可借量、场地空闲、耗材余量，答借用 / 报废 / 盘点等制度问题</p>
        </div>
      </div>
      <div class="eqai__modes">
        <button :class="['eqai__mode', mode === 'data' ? 'eqai__mode--on' : '']" @click="switchMode('data')">
          <span class="eqai__mode-name">业务查询</span>
          <span class="eqai__mode-tip">实时数据 · 规则引擎</span>
        </button>
        <button :class="['eqai__mode', mode === 'policy' ? 'eqai__mode--on' : '']" @click="switchMode('policy')">
          <span class="eqai__mode-name">制度问答</span>
          <span class="eqai__mode-tip">DeepSeek 驱动</span>
        </button>
      </div>
    </header>

    <div class="eqai__body">
      <section ref="chatRef" class="eqai__chat">
        <div v-for="(m, i) in messages" :key="i" :class="['eqai__msg', m.role === 'user' ? 'eqai__msg--user' : 'eqai__msg--bot']">
          <div v-if="m.role === 'bot'" class="eqai__avatar">AI</div>
          <div :class="['eqai__bubble', m.error ? 'eqai__bubble--error' : '']">
            <p class="eqai__text">
              {{ formatText(m.text)
              }}<i v-if="streaming && i === messages.length - 1 && m.role === 'bot'" class="eqai__cursor" aria-hidden="true"></i>
            </p>
            <div v-if="m.items && m.items.length" class="eqai__cards">
              <div v-for="(it, k) in m.items" :key="k" class="eqai__card" :style="{ '--i': k }">
                <div class="eqai__card-top">
                  <span class="eqai__card-title">{{ it.title }}</span>
                  <span :class="['eqai__tag', it.tone === 'warn' ? 'eqai__tag--warn' : 'eqai__tag--ok']">{{ it.tag }}</span>
                </div>
                <span class="eqai__card-desc">{{ it.desc }}</span>
              </div>
            </div>
          </div>
        </div>
        <div v-if="busy && !streaming" class="eqai__msg eqai__msg--bot">
          <div class="eqai__avatar">AI</div>
          <div class="eqai__bubble eqai__typing"><i></i><i></i><i></i></div>
        </div>
      </section>

      <aside class="eqai__side">
        <h3 class="eqai__side-title">可以这样问</h3>
        <button v-for="(s, i) in suggestions" :key="s" class="eqai__quick" :style="{ '--i': i }" @click="send(s)">
          <i class="eqai__quick-idx">{{ String(i + 1).padStart(2, '0') }}</i>
          <span>{{ s }}</span>
        </button>
        <div class="eqai__note">
          <p>{{ mode === 'data' ? '它是怎么答的' : '这一页怎么答的' }}</p>
          <span v-if="mode === 'data'">先识别意图，再实时查设备、场地、耗材与业务单据；规则类问题走本地知识库。不依赖外部大模型，断网也能用。</span>
          <span v-else>制度问题交给 DeepSeek 大模型回答，口径固定在提示词里的 16 条实验室规则，涉及实时库存会引导回「业务查询」。</span>
        </div>
      </aside>
    </div>

    <footer class="eqai__foot">
      <a-input
        v-model:value="input"
        class="eqai__input"
        :placeholder="placeholder"
        :disabled="busy"
        @press-enter="send()"
      />
      <a-button type="primary" class="eqai__send" :loading="busy" @click="send()">发送</a-button>
    </footer>
  </div>
</template>

<script lang="ts" name="eqai-assistant" setup>
  import { ref, computed, nextTick, onMounted } from 'vue';
  import { getToken } from '@/utils/auth';
  import { askAi, type AiItem } from './EqAi.api';

  type Mode = 'data' | 'policy';

  interface Message {
    role: 'user' | 'bot';
    text: string;
    items?: AiItem[];
    error?: boolean;
  }

  /** 制度问答对应的 airag 应用 id（AI 能力已从菜单隐藏，这里按 id 直连） */
  const POLICY_APP_ID = '2026120800000000000000000000a001';

  const chatRef = ref<HTMLElement | null>(null);
  const input = ref('');
  const mode = ref<Mode>('data');
  const loading = ref(false);
  const policyLoading = ref(false);
  const streaming = ref(false);

  const dataSuggestions = ref<string[]>([
    '示波器还有几台能借',
    '明天晚上 7 点找 20 人的实验室',
    '低库存耗材有哪些',
    '借用流程是什么',
  ]);
  const policySuggestions = ref<string[]>([
    '设备能借几天？可以续借吗？',
    '设备损坏了怎么赔偿？',
    '设备报废要走什么流程？',
    '预约了场地没去会有什么后果？',
  ]);

  const dataMessages = ref<Message[]>([
    {
      role: 'bot',
      text: '你好，我是 LabShare Platform 的智能助手。直接问我库存、场地和规则，比如“交换机还能借几台”。',
    },
  ]);
  const policyMessages = ref<Message[]>([
    {
      role: 'bot',
      text: '我是制度问答助手，基于 DeepSeek。问我借用期限、损坏赔偿、报废流程、预约冲突、耗材领用这些规则问题。',
    },
  ]);

  const messages = computed<Message[]>(() => (mode.value === 'data' ? dataMessages.value : policyMessages.value));
  const suggestions = computed<string[]>(() => (mode.value === 'data' ? dataSuggestions.value : policySuggestions.value));
  const busy = computed<boolean>(() => (mode.value === 'data' ? loading.value : policyLoading.value));
  const placeholder = computed<string>(() =>
    mode.value === 'data'
      ? '例如：示波器还有几台能借 / 明天晚上 7 点找 20 人的实验室'
      : '例如：设备损坏了怎么赔偿 / 报废要走什么流程'
  );

  function scrollBottom() {
    nextTick(() => {
      const el = chatRef.value;
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }

  /** 大模型返回里带 markdown 标记，气泡按纯文本渲染，这里去掉记号保留文字 */
  function formatText(text: string): string {
    return (text || '')
      .replace(/\*\*/g, '')
      .replace(/^\s*#{1,6}\s*/gm, '')
      .replace(/`/g, '');
  }

  function switchMode(next: Mode) {
    if (mode.value === next) {
      return;
    }
    mode.value = next;
    scrollBottom();
  }

  async function send(text?: string) {
    const q = (text ?? input.value ?? '').trim();
    if (!q || busy.value) {
      return;
    }
    input.value = '';
    if (mode.value === 'data') {
      await sendData(q);
    } else {
      await sendPolicy(q);
    }
  }

  async function sendData(q: string) {
    dataMessages.value.push({ role: 'user', text: q });
    loading.value = true;
    scrollBottom();
    try {
      const res: any = await askAi(q);
      const data = res?.result ?? res ?? {};
      dataMessages.value.push({
        role: 'bot',
        text: data.answer || '没有拿到回答，请稍后再试。',
        items: data.items || [],
      });
      if (Array.isArray(data.suggestions) && data.suggestions.length) {
        dataSuggestions.value = data.suggestions;
      }
    } catch (e: any) {
      const detail = e?.response?.data?.message || e?.message;
      const reason = typeof detail === 'string' && detail ? `（${detail}）` : '';
      dataMessages.value.push({
        role: 'bot',
        text: `接口没通${reason}。先确认后端 8080 已启动、登录未过期，再试一次。`,
        error: true,
      });
    } finally {
      loading.value = false;
      scrollBottom();
    }
  }

  /** 多轮会话 id，后端首次返回后复用，保证追问有上下文 */
  let policyConvId = '';

  async function sendPolicy(q: string) {
    policyMessages.value.push({ role: 'user', text: q });
    const bot: Message = { role: 'bot', text: '正在思考…' };
    policyMessages.value.push(bot);
    policyLoading.value = true;
    streaming.value = false;
    scrollBottom();
    let acc = '';
    try {
      const base = (import.meta as any).env?.VITE_GLOB_API_URL || '/jeecgboot';
      const token = getToken();
      const res = await fetch(`${base}/airag/chat/send`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { 'X-Access-Token': token as string } : {}),
        },
        body: JSON.stringify({
          content: q,
          appId: POLICY_APP_ID,
          conversationId: policyConvId,
          topicId: '',
          images: [],
          files: [],
          responseMode: 'streaming',
          flowInputs: {},
          enableSearch: false,
          enableThink: false,
          enableDraw: false,
          drawModelId: '',
          sessionType: '',
        }),
      });
      if (!res.ok || !res.body) {
        throw new Error('HTTP ' + res.status);
      }
      streaming.value = true;
      const reader = res.body.getReader();
      const decoder = new TextDecoder('utf-8');
      let buf = '';
      while (true) {
        const { done, value } = await reader.read();
        if (done) {
          break;
        }
        buf += decoder.decode(value, { stream: true });
        let idx = buf.indexOf('\n\n');
        while (idx >= 0) {
          const chunk = buf.slice(0, idx);
          buf = buf.slice(idx + 2);
          const line = chunk.split('\n').find((l) => l.startsWith('data:'));
          if (line) {
            let evt: any = null;
            try {
              evt = JSON.parse(line.slice(5));
            } catch (e) {
              evt = null;
            }
            if (evt) {
              if (evt.conversationId) {
                policyConvId = evt.conversationId;
              }
              if (evt.event === 'MESSAGE' && evt.data && typeof evt.data.message === 'string') {
                acc += evt.data.message;
                bot.text = acc;
                scrollBottom();
              } else if (evt.event === 'ERROR') {
                throw new Error((evt.data && evt.data.message) || 'AI 返回错误');
              }
            }
          }
          idx = buf.indexOf('\n\n');
        }
      }
      if (!acc) {
        bot.text = '没有拿到回答，请稍后再试。';
      }
    } catch (e: any) {
      bot.text = '制度问答暂时不可用（' + (e && e.message ? e.message : '请求失败') + '）。可以切到「业务查询」查规则，或稍后再试。';
      bot.error = true;
    } finally {
      policyLoading.value = false;
      streaming.value = false;
      scrollBottom();
    }
  }

  onMounted(scrollBottom);
</script>

<style scoped lang="less">
  .eqai {
    display: flex;
    flex-direction: column;
    height: calc(100vh - 180px);
    min-height: 560px;
    border-radius: 6px;
    background: var(--eq-surface);
    overflow: hidden;
    border: 1px solid var(--eq-line);
  }

  /* ---------- 头部 ---------- */
  .eqai__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    padding: 17px 22px;
    background: var(--eq-surface);
    border-bottom: 1px solid var(--eq-line);
    flex: none;
  }
  .eqai__head-main {
    display: flex;
    align-items: center;
    gap: 13px;
    min-width: 0;
  }
  .eqai__logo {
    flex: none;
    width: 42px;
    height: 42px;
    border-radius: 4px;
    background: var(--eq-ink);
    color: var(--eq-lime);
    font-family: var(--eq-mono);
    font-weight: 700;
    font-size: 13px;
    display: flex;
    align-items: center;
    justify-content: center;
    letter-spacing: 0.06em;
  }
  .eqai__eyebrow {
    display: flex;
    align-items: center;
    gap: 7px;
    margin-bottom: 4px;
    font-family: var(--eq-mono);
    font-size: 10px;
    letter-spacing: 0.16em;
    color: var(--eq-teal);

    i {
      width: 6px;
      height: 6px;
      background: var(--eq-lime);
      box-shadow: 0 0 0 1px rgba(18, 32, 27, 0.45);
    }
  }
  .eqai__title {
    margin: 0;
    font-size: 19px;
    font-weight: 750;
    color: var(--eq-ink);
    letter-spacing: -0.2px;
  }
  .eqai__sub {
    margin: 4px 0 0;
    font-size: 12.5px;
    color: var(--eq-muted);
  }

  /* 模式切换：方形分段开关（墨色选中 + 黄绿字） */
  .eqai__modes {
    flex: none;
    display: flex;
    gap: 3px;
    padding: 3px;
    background: var(--eq-surface-2);
    border: 1px solid var(--eq-line);
    border-radius: 4px;
  }
  .eqai__mode {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
    padding: 7px 13px;
    border: 1px solid transparent;
    border-radius: 3px;
    background: transparent;
    cursor: pointer;
    transition: background-color 0.18s ease, color 0.18s ease;
  }
  .eqai__mode-name {
    font-size: 13px;
    font-weight: 650;
    color: var(--eq-secondary);
    line-height: 1.2;
  }
  .eqai__mode-tip {
    font-size: 10.5px;
    color: var(--eq-muted);
    line-height: 1.2;
  }
  .eqai__mode:hover .eqai__mode-name {
    color: var(--eq-ink);
  }
  .eqai__mode--on {
    background: var(--eq-ink);
    border-color: var(--eq-ink);
  }
  .eqai__mode--on .eqai__mode-name {
    color: var(--eq-lime);
  }
  .eqai__mode--on .eqai__mode-tip {
    color: rgba(233, 239, 233, 0.62);
  }
  .eqai__mode--on:hover .eqai__mode-name {
    color: var(--eq-lime);
  }

  /* ---------- 主体 ---------- */
  .eqai__body {
    flex: 1;
    display: flex;
    min-height: 0;
  }
  .eqai__chat {
    flex: 1;
    padding: 22px 24px;
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 15px;
    background-color: var(--eq-bg);
    background-image: linear-gradient(var(--eq-grid) 1px, transparent 1px),
      linear-gradient(90deg, var(--eq-grid) 1px, transparent 1px);
    background-size: 28px 28px;
  }

  .eqai__msg {
    display: flex;
    gap: 10px;
    align-items: flex-start;
  }
  .eqai__msg--user {
    justify-content: flex-end;
  }
  .eqai__avatar {
    flex: none;
    width: 30px;
    height: 30px;
    border-radius: 3px;
    background: var(--eq-ink);
    color: var(--eq-lime);
    font-family: var(--eq-mono);
    font-size: 9.5px;
    font-weight: 700;
    letter-spacing: 0.04em;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .eqai__bubble {
    max-width: 640px;
    padding: 12px 15px;
    border-radius: 3px 8px 8px 8px;
    background: var(--eq-surface);
    border: 1px solid var(--eq-line);
    box-shadow: none;
  }
  .eqai__bubble--error {
    background: #f4e3e0;
    border-color: #d9ada6;

    .eqai__text {
      color: #8f251d;
    }
  }
  .eqai__msg--user .eqai__bubble {
    background: var(--eq-ink);
    border-color: var(--eq-ink);
    border-radius: 8px 3px 8px 8px;
    box-shadow: none;
  }
  .eqai__msg--user .eqai__text {
    color: var(--eq-on-dark);
  }
  .eqai__text {
    margin: 0;
    font-size: 13.5px;
    line-height: 1.8;
    color: var(--eq-text);
    white-space: pre-wrap;
    word-break: break-word;
  }

  .eqai__cards {
    margin-top: 11px;
    display: grid;
    gap: 8px;
  }
  .eqai__card {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 10px 12px;
    border-radius: 4px;
    background: var(--eq-field);
    border: 1px solid var(--eq-line-soft);
  }
  .eqai__card-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }
  .eqai__card-title {
    font-size: 13px;
    font-weight: 650;
    color: var(--eq-ink);
  }
  .eqai__card-desc {
    font-size: 12px;
    color: var(--eq-secondary);
    line-height: 1.65;
  }
  .eqai__tag {
    flex: none;
    font-family: var(--eq-mono);
    font-size: 10px;
    padding: 2px 7px;
    border-radius: 3px;
    border: 1px solid transparent;
  }
  .eqai__tag--ok {
    color: #17734a;
    background: #e2f0ea;
    border-color: #bedfd2;
  }
  .eqai__tag--warn {
    color: #8e5a0a;
    background: #f3ead7;
    border-color: #dec79e;
  }

  .eqai__typing i {
    display: inline-block;
    width: 6px;
    height: 6px;
    margin: 0 3px;
    border-radius: 1px;
    background: #93a29a;
    animation: eqai-bounce 1.1s infinite;
  }
  .eqai__typing i:nth-child(2) {
    animation-delay: 0.15s;
  }
  .eqai__typing i:nth-child(3) {
    animation-delay: 0.3s;
  }
  @keyframes eqai-bounce {
    0%,
    60%,
    100% {
      transform: translateY(0);
      opacity: 0.5;
    }
    30% {
      transform: translateY(-4px);
      opacity: 1;
    }
  }

  /* ---------- 右侧建议栏：平铺索引，不用一叠按钮盒子 ---------- */
  .eqai__side {
    width: 260px;
    flex: none;
    padding: 21px 18px;
    background: var(--eq-surface);
    border-left: 1px solid var(--eq-line);
    display: flex;
    flex-direction: column;
    gap: 0;
    overflow-y: auto;
  }
  .eqai__side-title {
    display: flex;
    align-items: center;
    gap: 11px;
    margin: 0 0 10px;
    font-size: 12.5px;
    font-weight: 750;
    color: var(--eq-ink);

    &::before {
      content: '';
      flex: none;
      width: 7px;
      height: 7px;
      margin-right: 3px;
      background: var(--eq-ink);
      box-shadow: 3px 3px 0 var(--eq-lime);
    }
  }
  .eqai__quick {
    display: flex;
    align-items: center;
    gap: 9px;
    text-align: left;
    font-size: 12.5px;
    color: var(--eq-text);
    background: transparent;
    border: 0;
    border-bottom: 1px solid var(--eq-line-soft);
    border-radius: 0;
    padding: 10px 5px;
    cursor: pointer;
    transition: background-color 0.16s ease, color 0.16s ease;
  }
  .eqai__side-title + .eqai__quick {
    border-top: 1px solid var(--eq-line-soft);
  }
  .eqai__quick-idx {
    flex: none;
    font-family: var(--eq-mono);
    font-size: 9.5px;
    font-style: normal;
    letter-spacing: 0.04em;
    color: var(--eq-teal);
  }
  .eqai__quick:hover {
    background: var(--eq-field);
    color: var(--eq-ink);
  }
  .eqai__note {
    margin-top: auto;
    padding: 12px 13px;
    border-radius: 4px;
    background: var(--eq-surface-2);
    border: 1px solid var(--eq-line-soft);
    border-left: 3px solid var(--eq-ink);
  }
  .eqai__note p {
    margin: 0 0 6px;
    font-size: 12px;
    font-weight: 700;
    color: var(--eq-ink);
  }
  .eqai__note span {
    font-size: 11.5px;
    line-height: 1.75;
    color: var(--eq-secondary);
  }

  /* ---------- 底部输入 ---------- */
  .eqai__foot {
    flex: none;
    display: flex;
    gap: 9px;
    padding: 14px 22px 17px;
    background: var(--eq-surface);
    border-top: 1px solid var(--eq-line);
  }
  .eqai__input {
    height: 42px;
    border-radius: 4px;
    font-size: 13.5px;
  }
  .eqai__send.ant-btn {
    height: 42px;
    border-radius: 4px;
    padding: 0 23px;
    font-weight: 750;
    letter-spacing: 0.06em;
    color: var(--eq-lime);
  }

  /* ================================================================
     v1.6 台面动效：气泡入场、流式光标、模式开关反馈、建议列表、AI 标识扫光
     ================================================================ */
  .eqai__logo {
    position: relative;
    overflow: hidden;

    &::after {
      content: '';
      position: absolute;
      top: 0;
      bottom: 0;
      left: 0;
      width: 60%;
      background: linear-gradient(100deg, transparent, rgba(201, 235, 90, 0.5), transparent);
      transform: translateX(-160%) skewX(-18deg);
      animation: eqai-logo-beam 4.2s ease-in-out 1s infinite;
    }
  }
  @keyframes eqai-logo-beam {
    0% {
      transform: translateX(-160%) skewX(-18deg);
    }
    55%,
    100% {
      transform: translateX(260%) skewX(-18deg);
    }
  }
  .eqai__eyebrow i {
    animation: eq-breathe 2.2s ease-in-out infinite;
  }

  /* 模式切换：按压回弹 + 选中文字淡入 */
  .eqai__mode {
    transition: background-color 0.18s ease, color 0.18s ease, transform 0.16s var(--eq-ease-out);
  }
  .eqai__mode:active {
    transform: scale(0.965);
  }
  .eqai__mode--on .eqai__mode-name {
    animation: eq-fade-in 0.25s ease;
  }

  /* 消息入场：用户气泡自右滑入，AI 自左滑入 */
  .eqai__msg--bot .eqai__bubble,
  .eqai__msg--bot .eqai__avatar {
    animation: eqai-in-bot 0.36s var(--eq-ease-out) backwards;
  }
  .eqai__msg--user .eqai__bubble {
    animation: eqai-in-user 0.32s var(--eq-ease-out) backwards;
  }
  @keyframes eqai-in-bot {
    from {
      opacity: 0;
      transform: translate3d(-8px, 5px, 0) scale(0.985);
    }
  }
  @keyframes eqai-in-user {
    from {
      opacity: 0;
      transform: translate3d(10px, 4px, 0) scale(0.97);
    }
  }

  /* 流式回答末尾的光标 */
  .eqai__cursor {
    display: inline-block;
    width: 7px;
    height: 13px;
    margin-left: 3px;
    vertical-align: -2px;
    background: var(--eq-teal);
    animation: eq-blink 0.9s steps(1) infinite;
  }

  /* 回答里的数据卡片：逐张上浮 */
  .eqai__card {
    animation: eq-rise-in 0.42s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 55ms + 80ms);
  }

  /* 建议问题：逐条落位，悬停右滑 */
  .eqai__quick {
    animation: eq-rise-in 0.45s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 46ms + 120ms);
    transition: background-color 0.16s ease, color 0.16s ease, transform 0.2s var(--eq-ease-out);

    &:hover {
      transform: translateX(3px);
    }
    &:active {
      transform: translateX(3px) scale(0.985);
    }
  }

  /* 输入框聚焦：柔和信号光圈 */
  .eqai__foot:focus-within .eqai__input {
    box-shadow: 0 0 0 2px rgba(20, 101, 95, 0.16);
  }

  @media (max-width: 1200px) {
    .eqai__side {
      width: 224px;
    }
    .eqai__modes .eqai__mode-tip {
      display: none;
    }
    .eqai__mode {
      padding: 8px 12px;
    }
  }
  @media (max-width: 900px) {
    .eqai__head {
      flex-direction: column;
      align-items: flex-start;
      gap: 12px;
    }
    .eqai__body {
      flex-direction: column;
    }
    .eqai__side {
      width: auto;
      border-left: none;
      border-top: 1px solid var(--eq-line);
      max-height: 180px;
    }
    .eqai__note {
      display: none;
    }
  }
</style>
