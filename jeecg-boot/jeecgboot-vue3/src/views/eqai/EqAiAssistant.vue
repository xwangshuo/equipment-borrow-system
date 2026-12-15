<template>
  <div class="eqai">
    <header class="eqai__head">
      <div class="eqai__head-main">
        <div class="eqai__logo">AI</div>
        <div>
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
            <p class="eqai__text">{{ formatText(m.text) }}</p>
            <div v-if="m.items && m.items.length" class="eqai__cards">
              <div v-for="(it, k) in m.items" :key="k" class="eqai__card">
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
        <button v-for="s in suggestions" :key="s" class="eqai__quick" @click="send(s)">{{ s }}</button>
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
    } catch (e) {
      dataMessages.value.push({ role: 'bot', text: '接口没通。先确认后端 8080 已启动、登录未过期，再试一次。', error: true });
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
    border-radius: 16px;
    background: #f6f8fb;
    overflow: hidden;
    border: 1px solid #e6ebf2;
  }

  .eqai__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 20px;
    padding: 16px 24px;
    background: #fff;
    border-bottom: 1px solid #e9eef5;
    flex: none;
  }
  .eqai__head-main {
    display: flex;
    align-items: center;
    gap: 14px;
    min-width: 0;
  }
  .eqai__logo {
    flex: none;
    width: 42px;
    height: 42px;
    border-radius: 12px;
    background: linear-gradient(135deg, #2563eb, #38bdf8);
    color: #fff;
    font-weight: 700;
    font-size: 15px;
    display: flex;
    align-items: center;
    justify-content: center;
    letter-spacing: 0.5px;
  }
  .eqai__title {
    margin: 0;
    font-size: 19px;
    font-weight: 600;
    color: #111827;
    letter-spacing: 0.3px;
  }
  .eqai__sub {
    margin: 3px 0 0;
    font-size: 12px;
    color: #6b7280;
  }

  .eqai__modes {
    flex: none;
    display: flex;
    gap: 8px;
    padding: 4px;
    background: #f2f5fa;
    border-radius: 12px;
  }
  .eqai__mode {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
    padding: 8px 14px;
    border: 1px solid transparent;
    border-radius: 9px;
    background: transparent;
    cursor: pointer;
    transition: all 0.18s ease;
  }
  .eqai__mode-name {
    font-size: 13px;
    font-weight: 600;
    color: #344054;
    line-height: 1.2;
  }
  .eqai__mode-tip {
    font-size: 11px;
    color: #98a2b3;
    line-height: 1.2;
  }
  .eqai__mode--on {
    background: #fff;
    border-color: #d7e3ff;
    box-shadow: 0 2px 6px rgba(37, 99, 235, 0.1);
  }
  .eqai__mode--on .eqai__mode-name {
    color: #2563eb;
  }
  .eqai__mode--on .eqai__mode-tip {
    color: #6f9bff;
  }
  .eqai__mode:hover .eqai__mode-name {
    color: #2563eb;
  }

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
    gap: 16px;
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
    border-radius: 9px;
    background: #e8f0ff;
    color: #2563eb;
    font-size: 11px;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .eqai__bubble {
    max-width: 640px;
    padding: 12px 16px;
    border-radius: 12px;
    background: #fff;
    border: 1px solid #e6ebf2;
    box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  }
  .eqai__bubble--error {
    background: #fffbfa;
    border-color: #fecdca;
  }
  .eqai__msg--user .eqai__bubble {
    background: #2563eb;
    border-color: #2563eb;
    box-shadow: 0 6px 14px rgba(37, 99, 235, 0.18);
  }
  .eqai__msg--user .eqai__text {
    color: #fff;
  }
  .eqai__text {
    margin: 0;
    font-size: 13.5px;
    line-height: 1.75;
    color: #1f2937;
    white-space: pre-wrap;
    word-break: break-word;
  }

  .eqai__cards {
    margin-top: 12px;
    display: grid;
    gap: 8px;
  }
  .eqai__card {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 10px 12px;
    border-radius: 9px;
    background: #f8fafc;
    border: 1px solid #e8eef6;
  }
  .eqai__card-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
  }
  .eqai__card-title {
    font-size: 13px;
    font-weight: 600;
    color: #111827;
  }
  .eqai__card-desc {
    font-size: 12px;
    color: #667085;
    line-height: 1.6;
  }
  .eqai__tag {
    flex: none;
    font-size: 11px;
    padding: 2px 8px;
    border-radius: 999px;
    border: 1px solid transparent;
  }
  .eqai__tag--ok {
    color: #067647;
    background: #ecfdf3;
    border-color: #abefc6;
  }
  .eqai__tag--warn {
    color: #b54708;
    background: #fffaeb;
    border-color: #fedf89;
  }

  .eqai__typing i {
    display: inline-block;
    width: 6px;
    height: 6px;
    margin: 0 3px;
    border-radius: 50%;
    background: #94a3b8;
    animation: eqai-bounce 1.1s infinite;
  }
  .eqai__typing i:nth-child(2) {
    animation-delay: 0.15s;
  }
  .eqai__typing i:nth-child(3) {
    animation-delay: 0.3s;
  }
  @keyframes eqai-bounce {
    0%, 60%, 100% {
      transform: translateY(0);
      opacity: 0.5;
    }
    30% {
      transform: translateY(-4px);
      opacity: 1;
    }
  }

  .eqai__side {
    width: 258px;
    flex: none;
    padding: 22px 18px;
    background: #fff;
    border-left: 1px solid #e9eef5;
    display: flex;
    flex-direction: column;
    gap: 8px;
    overflow-y: auto;
  }
  .eqai__side-title {
    margin: 0 0 4px;
    font-size: 13px;
    font-weight: 600;
    color: #111827;
  }
  .eqai__quick {
    text-align: left;
    font-size: 12.5px;
    color: #344054;
    background: #f8fafc;
    border: 1px solid #e6ebf2;
    border-radius: 9px;
    padding: 9px 11px;
    cursor: pointer;
    transition: all 0.18s ease;
  }
  .eqai__quick:hover {
    border-color: #2563eb;
    color: #2563eb;
    background: #f4f8ff;
  }
  .eqai__note {
    margin-top: auto;
    padding: 12px;
    border-radius: 10px;
    background: #f6f8fb;
    border: 1px dashed #dde5f0;
  }
  .eqai__note p {
    margin: 0 0 6px;
    font-size: 12px;
    font-weight: 600;
    color: #344054;
  }
  .eqai__note span {
    font-size: 11.5px;
    line-height: 1.7;
    color: #7a8699;
  }

  .eqai__foot {
    flex: none;
    display: flex;
    gap: 10px;
    padding: 14px 24px 18px;
    background: #fff;
    border-top: 1px solid #e9eef5;
  }
  .eqai__input {
    border-radius: 10px;
  }
  .eqai__send {
    border-radius: 10px;
    padding: 0 22px;
  }

  @media (max-width: 1200px) {
    .eqai__side {
      width: 220px;
    }
    .eqai__modes .eqai__mode-tip {
      display: none;
    }
    .eqai__mode {
      padding: 8px 10px;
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
      border-top: 1px solid #e9eef5;
      max-height: 180px;
    }
  }
</style>
