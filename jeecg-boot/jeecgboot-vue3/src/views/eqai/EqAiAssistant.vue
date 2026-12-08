<template>
  <div class="eqai">
    <header class="eqai__head">
      <div class="eqai__head-main">
        <div class="eqai__logo">AI</div>
        <div>
          <h1 class="eqai__title">实验室智能助手</h1>
          <p class="eqai__sub">查设备可借量、场地空闲、耗材余量，答借用 / 报废 / 盘点规则</p>
        </div>
      </div>
      <span class="eqai__badge">本地规则引擎 · 实时数据</span>
    </header>

    <div class="eqai__body">
      <section ref="chatRef" class="eqai__chat">
        <div v-for="(m, i) in messages" :key="i" :class="['eqai__msg', m.role === 'user' ? 'eqai__msg--user' : 'eqai__msg--bot']">
          <div v-if="m.role === 'bot'" class="eqai__avatar">AI</div>
          <div class="eqai__bubble">
            <p class="eqai__text">{{ m.text }}</p>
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
        <div v-if="loading" class="eqai__msg eqai__msg--bot">
          <div class="eqai__avatar">AI</div>
          <div class="eqai__bubble eqai__typing"><i></i><i></i><i></i></div>
        </div>
      </section>

      <aside class="eqai__side">
        <h3 class="eqai__side-title">可以这样问</h3>
        <button v-for="s in suggestions" :key="s" class="eqai__quick" @click="send(s)">{{ s }}</button>
        <div class="eqai__note">
          <p>它是怎么答的</p>
          <span>先识别意图，再实时查设备、场地、耗材与业务单据；规则类问题走本地知识库。不依赖外部大模型，断网也能用。</span>
        </div>
      </aside>
    </div>

    <footer class="eqai__foot">
      <a-input
        v-model:value="input"
        class="eqai__input"
        placeholder="例如：示波器还有几台能借 / 明天晚上 7 点找 20 人的实验室"
        :disabled="loading"
        @press-enter="send()"
      />
      <a-button type="primary" class="eqai__send" :loading="loading" @click="send()">发送</a-button>
    </footer>
  </div>
</template>

<script lang="ts" name="eqai-assistant" setup>
  import { ref, nextTick, onMounted } from 'vue';
  import { askAi, type AiItem } from './EqAi.api';

  interface Message {
    role: 'user' | 'bot';
    text: string;
    items?: AiItem[];
  }

  const chatRef = ref<HTMLElement | null>(null);
  const input = ref('');
  const loading = ref(false);
  const suggestions = ref<string[]>([
    '示波器还有几台能借',
    '明天晚上 7 点找 20 人的实验室',
    '低库存耗材有哪些',
    '借用流程是什么',
  ]);
  const messages = ref<Message[]>([
    {
      role: 'bot',
      text: '你好，我是实验室资源平台的智能助手。直接问我库存、场地和规则，比如“交换机还能借几台”。',
    },
  ]);

  function scrollBottom() {
    nextTick(() => {
      const el = chatRef.value;
      if (el) {
        el.scrollTop = el.scrollHeight;
      }
    });
  }

  async function send(text?: string) {
    const q = (text ?? input.value ?? '').trim();
    if (!q || loading.value) {
      return;
    }
    messages.value.push({ role: 'user', text: q });
    input.value = '';
    loading.value = true;
    scrollBottom();
    try {
      const res: any = await askAi(q);
      const data = res?.result ?? res ?? {};
      messages.value.push({
        role: 'bot',
        text: data.answer || '没有拿到回答，请稍后再试。',
        items: data.items || [],
      });
      if (Array.isArray(data.suggestions) && data.suggestions.length) {
        suggestions.value = data.suggestions;
      }
    } catch (e) {
      messages.value.push({ role: 'bot', text: '接口没通。先确认后端 8080 已启动、登录未过期，再试一次。' });
    } finally {
      loading.value = false;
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
    padding: 18px 24px;
    background: #fff;
    border-bottom: 1px solid #e9eef5;
    flex: none;
  }
  .eqai__head-main {
    display: flex;
    align-items: center;
    gap: 14px;
  }
  .eqai__logo {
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
  .eqai__badge {
    font-size: 12px;
    color: #2563eb;
    background: #eff4ff;
    border: 1px solid #d7e3ff;
    border-radius: 999px;
    padding: 5px 12px;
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
</style>
