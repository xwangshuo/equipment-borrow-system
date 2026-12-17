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
          <span class="eqai__mode-tip">DeepSeek · 自带 Key 可配</span>
        </button>
      </div>
    </header>

    <!-- 制度问答：个人 API Key 状态条（Key 只保存在本机浏览器，队友各自填写即可用） -->
    <div v-if="mode === 'policy'" class="eqai__policybar" :class="{ 'is-ready': hasPersonalKey }">
      <span class="eqai__policybar-main">
        <i class="eqai__policybar-led" aria-hidden="true"></i>
        <b>个人 API Key</b>
        <span class="eqai__policybar-sep">·</span>
        <span v-if="hasPersonalKey" class="eqai__policybar-val is-on">
          {{ maskedKey }} · {{ policyModelLabel }}<template v-if="policyCfg.baseUrl"> · 自定义地址</template>
        </span>
        <span v-else class="eqai__policybar-val">未配置：可先尝试服务端默认模型，或填写自己的 Key 后使用</span>
      </span>
      <span class="eqai__policybar-actions">
        <button type="button" class="eqai__policybar-btn" @click="openKeyModal">
          {{ hasPersonalKey ? '更换 / 清除 Key' : '设置 API Key' }}
        </button>
      </span>
    </div>

    <!-- 智能助手 2.0：工具注册表 + 内置评测（可展开；接口失败静默隐藏，不影响聊天） -->
    <div v-if="mode === 'data' && toolPanelVisible" class="eqai__tools" :class="{ 'is-open': toolsOpen }">
      <button type="button" class="eqai__tools-bar" :aria-expanded="toolsOpen" @click="toolsOpen = !toolsOpen">
        <span class="eqai__tools-bar-main">
          <i class="eqai__tools-led" aria-hidden="true"></i>
          <b>工具注册表 {{ toolsTotal }} 项</b>
          <span class="eqai__tools-sep">·</span>
          <b v-if="evalInfo" :class="['eqai__tools-eval', evalInfo.allPass ? 'is-ok' : 'is-warn']">
            评测 {{ evalInfo.passed }}/{{ evalInfo.total }}
          </b>
          <span v-else class="eqai__tools-muted">评测暂未返回</span>
          <span v-if="evalInfo" class="eqai__tools-muted">
            · 平均 {{ formatMs(evalInfo.avgMs) }}ms · 准确率 {{ evalInfo.accuracy }}%
          </span>
        </span>
        <span class="eqai__tools-toggle">
          {{ toolsOpen ? '收起面板' : '展开工具面板' }}
          <i :class="{ 'is-open': toolsOpen }" aria-hidden="true">▾</i>
        </span>
      </button>
      <div v-show="toolsOpen" class="eqai__tools-body">
        <div v-if="evalInfo && evalInfo.cases.length" class="eqai__eval">
          <span class="eqai__eval-label">内置评测 {{ evalInfo.passed }}/{{ evalInfo.total }}</span>
          <span
            v-for="(c, ci) in evalInfo.cases"
            :key="ci"
            :class="['eqai__eval-case', c.pass ? 'is-pass' : 'is-fail']"
            :title="`${c.question} → 期望 ${c.expectedIntent} / 实际 ${c.actualIntent} · ${formatMs(c.ms)}ms`"
          >
            <i aria-hidden="true">{{ c.pass ? '✓' : '✕' }}</i>{{ c.question }}
          </span>
        </div>
        <div class="eqai__toolgrid">
          <div v-for="(t, ti) in tools" :key="t.name" class="eqai__tool" :style="{ '--i': ti }">
            <div class="eqai__tool-head">
              <code class="eqai__tool-name">{{ t.name }}</code>
              <span class="eqai__tool-label">{{ t.label }}</span>
              <span v-if="t.readOnly" class="eqai__tool-ro">只读</span>
            </div>
            <p class="eqai__tool-desc">{{ t.description }}</p>
            <div v-if="t.samples && t.samples.length" class="eqai__tool-samples">
              <button
                v-for="(s, si) in t.samples"
                :key="si"
                type="button"
                class="eqai__tool-sample"
                :disabled="busy"
                @click="send(s)"
              >
                {{ s }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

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
            <!-- 本轮工具调用轨迹（智能助手 2.0） -->
            <div v-if="m.role === 'bot' && m.tool" class="eqai__trace">
              <span class="eqai__trace-tag">
                <i aria-hidden="true"></i>工具 · {{ m.tool.label }} · {{ formatMs(m.tool.elapsedMs) }}ms
              </span>
              <span v-if="m.tool.name" class="eqai__trace-name">{{ m.tool.name }}</span>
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
          <span v-else>制度问题交给 DeepSeek 大模型回答，口径固定在提示词里的 16 条实验室规则；可在上方填写自己的 API Key（仅保存在本机浏览器），涉及实时库存会引导回「业务查询」。</span>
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

    <!-- 个人 API Key 设置弹窗（Teleport 到 body，避免被 .eqai 裁剪） -->
    <Teleport to="body">
      <div
        v-if="keyModalOpen"
        class="eqai-key"
        role="dialog"
        aria-modal="true"
        aria-labelledby="eqai-key-title"
        @click.self="closeKeyModal"
        @keydown.esc="closeKeyModal"
      >
        <div class="eqai-key__panel">
          <header class="eqai-key__head">
            <div>
              <span class="eqai-key__eyebrow">POLICY Q&amp;A / 自带 Key</span>
              <h2 id="eqai-key-title" class="eqai-key__title">配置制度问答 API Key</h2>
            </div>
            <button type="button" class="eqai-key__x" aria-label="关闭" @click="closeKeyModal">×</button>
          </header>
          <p class="eqai-key__desc">
            Key 只保存在当前浏览器（localStorage），仅随你的制度问答请求发送，<b>不会写入服务器数据库或日志</b>。发给队友后，每个人填写自己的 Key 就能用。
          </p>
          <label class="eqai-key__field">
            <span class="eqai-key__label">API Key <i>*</i></span>
            <div class="eqai-key__secret">
              <input
                ref="keyInputRef"
                v-model="keyDraft.apiKey"
                :type="keyVisible ? 'text' : 'password'"
                class="eqai-key__input"
                placeholder="sk-..."
                autocomplete="off"
                spellcheck="false"
                @keyup.enter="saveKeySettings"
              />
              <button type="button" class="eqai-key__eye" @click="keyVisible = !keyVisible">
                {{ keyVisible ? '隐藏' : '显示' }}
              </button>
            </div>
          </label>
          <button type="button" class="eqai-key__adv-toggle" @click="advancedOpen = !advancedOpen">
            {{ advancedOpen ? '收起高级选项 ▴' : '高级选项：API 地址 / 模型 ▾' }}
          </button>
          <div v-if="advancedOpen" class="eqai-key__adv">
            <label class="eqai-key__field">
              <span class="eqai-key__label">API 地址（留空使用 DeepSeek 默认）</span>
              <input
                v-model="keyDraft.baseUrl"
                type="text"
                class="eqai-key__input"
                placeholder="https://api.deepseek.com/v1"
                autocomplete="off"
                spellcheck="false"
              />
            </label>
            <label class="eqai-key__field">
              <span class="eqai-key__label">模型（留空使用 deepseek-chat）</span>
              <input
                v-model="keyDraft.model"
                type="text"
                class="eqai-key__input"
                placeholder="deepseek-chat"
                autocomplete="off"
                spellcheck="false"
              />
            </label>
            <p class="eqai-key__hint">兼容 OpenAI Chat Completions 协议；使用硅基流动等第三方服务时，填对应的 API 地址和模型名即可。</p>
          </div>
          <p v-if="keyFormErr" class="eqai-key__err" role="alert">{{ keyFormErr }}</p>
          <footer class="eqai-key__foot">
            <button v-if="hasPersonalKey" type="button" class="eqai-key__btn eqai-key__btn--danger" @click="clearKeySettings">
              清除 Key
            </button>
            <span class="eqai-key__spacer"></span>
            <button type="button" class="eqai-key__btn" @click="closeKeyModal">取消</button>
            <button type="button" class="eqai-key__btn eqai-key__btn--primary" @click="saveKeySettings">保存</button>
          </footer>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script lang="ts" name="eqai-assistant" setup>
  import { ref, computed, watch, nextTick, onMounted } from 'vue';
  import { getToken } from '@/utils/auth';
  import { askAi, askAiPolicy, getAiTools, getAiEval, type AiItem, type AiToolDef, type AiToolTrace, type AiEvalResp } from './EqAi.api';

  type Mode = 'data' | 'policy';

  interface Message {
    role: 'user' | 'bot';
    text: string;
    items?: AiItem[];
    error?: boolean;
    /** 本轮命中的工具轨迹（数据模式） */
    tool?: AiToolTrace;
  }

  /** 制度问答对应的 airag 应用 id（AI 能力已从菜单隐藏，这里按 id 直连） */
  const POLICY_APP_ID = '2026120800000000000000000000a001';

  const chatRef = ref<HTMLElement | null>(null);
  const input = ref('');
  const mode = ref<Mode>('data');
  const loading = ref(false);
  const policyLoading = ref(false);
  const streaming = ref(false);

  // ---------- 制度问答：个人 API Key（仅本机浏览器 localStorage，服务端不落库、不记日志） ----------
  const POLICY_KEY_STORE = 'labshare.eqai.policy.v1';
  interface PolicyCfg {
    apiKey: string;
    baseUrl: string;
    model: string;
  }
  const policyCfg = ref<PolicyCfg>({ apiKey: '', baseUrl: '', model: '' });
  const hasPersonalKey = computed<boolean>(() => !!policyCfg.value.apiKey);
  const maskedKey = computed<string>(() => {
    const k = policyCfg.value.apiKey;
    if (!k) return '';
    return k.length <= 8 ? `${k.slice(0, 2)}••••` : `${k.slice(0, 3)}••••${k.slice(-4)}`;
  });
  const policyModelLabel = computed<string>(() => policyCfg.value.model || 'deepseek-chat');
  const keyModalOpen = ref(false);
  const keyVisible = ref(false);
  const advancedOpen = ref(false);
  const keyFormErr = ref('');
  const keyInputRef = ref<HTMLInputElement | null>(null);
  const keyDraft = ref<PolicyCfg>({ apiKey: '', baseUrl: '', model: '' });
  // 用户重新输入后立即收起旧报错
  watch(
    keyDraft,
    () => {
      if (keyFormErr.value) {
        keyFormErr.value = '';
      }
    },
    { deep: true }
  );

  function loadPolicyCfg() {
    try {
      const raw = window.localStorage.getItem(POLICY_KEY_STORE);
      if (!raw) return;
      const o = JSON.parse(raw);
      if (o && typeof o === 'object') {
        policyCfg.value = {
          apiKey: typeof o.apiKey === 'string' ? o.apiKey : '',
          baseUrl: typeof o.baseUrl === 'string' ? o.baseUrl : '',
          model: typeof o.model === 'string' ? o.model : '',
        };
      }
    } catch (e) {
      /* 本地存储不可用时按未配置处理 */
    }
  }
  function persistPolicyCfg() {
    try {
      const c = policyCfg.value;
      if (c.apiKey || c.baseUrl || c.model) {
        window.localStorage.setItem(POLICY_KEY_STORE, JSON.stringify(c));
      } else {
        window.localStorage.removeItem(POLICY_KEY_STORE);
      }
    } catch (e) {
      /* 忽略隐私模式等存储异常 */
    }
  }
  function openKeyModal() {
    keyDraft.value = { ...policyCfg.value };
    keyFormErr.value = '';
    keyVisible.value = false;
    advancedOpen.value = !!(policyCfg.value.baseUrl || policyCfg.value.model);
    keyModalOpen.value = true;
    nextTick(() => keyInputRef.value?.focus());
  }
  function closeKeyModal() {
    keyModalOpen.value = false;
    keyFormErr.value = '';
  }
  function saveKeySettings() {
    const apiKey = (keyDraft.value.apiKey || '').trim();
    const baseUrl = (keyDraft.value.baseUrl || '').trim().replace(/\/+$/, '');
    const model = (keyDraft.value.model || '').trim();
    if (!apiKey) {
      keyFormErr.value = '请填写 API Key（形如 sk-...）';
      return;
    }
    if (apiKey.length > 256) {
      keyFormErr.value = 'API Key 过长，请检查是否粘贴了多余内容';
      return;
    }
    if (baseUrl && !/^https?:\/\/\S+$/i.test(baseUrl)) {
      keyFormErr.value = 'API 地址需以 https:// 或 http:// 开头';
      return;
    }
    if (model && model.length > 100) {
      keyFormErr.value = '模型名称过长';
      return;
    }
    policyCfg.value = { apiKey, baseUrl, model };
    persistPolicyCfg();
    keyModalOpen.value = false;
    keyFormErr.value = '';
  }
  function clearKeySettings() {
    policyCfg.value = { apiKey: '', baseUrl: '', model: '' };
    keyDraft.value = { apiKey: '', baseUrl: '', model: '' };
    persistPolicyCfg();
    keyFormErr.value = '';
  }

  // ---------- 智能助手 2.0：工具注册表 + 内置评测（静默容错） ----------
  const tools = ref<AiToolDef[]>([]);
  const evalData = ref<AiEvalResp | null>(null);
  const toolsOpen = ref(false);
  let toolsRequested = false;

  const dataSuggestions = ref<string[]>([
    '示波器还有几台能借',
    '示波器借完了还有什么能替代',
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
      text: '我是制度问答助手，基于 DeepSeek。首次使用请点击上方「设置 API Key」填写你自己的 Key（只保存在本机浏览器）；也可以直接问我借用期限、损坏赔偿、报废流程、预约冲突、耗材领用这些规则问题。',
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

  /** 工具面板是否可见：接口失败（tools 为空）时静默隐藏 */
  const toolPanelVisible = computed<boolean>(() => tools.value.length > 0);
  const toolsTotal = computed<number>(() => tools.value.length);
  const evalInfo = computed(() => {
    const e = evalData.value;
    if (!e) return null;
    const cases = Array.isArray(e.cases) ? e.cases : [];
    const total = Number(e.total) || cases.length;
    const passed = Number(e.passed) || 0;
    const accuracy = Number(e.accuracy);
    const avgMs = Number(e.avgMs);
    return {
      total,
      passed,
      accuracy: Number.isFinite(accuracy) ? Math.round(accuracy * 10) / 10 : 0,
      avgMs: Number.isFinite(avgMs) ? avgMs : 0,
      allPass: total > 0 && passed === total,
      cases,
    };
  });

  /** 毫秒读数：整数原样，带小数保留 1 位 */
  function formatMs(v: any): string {
    const x = Number(v);
    if (!Number.isFinite(x) || x < 0) return '0';
    return String(Math.round(x * 10) / 10);
  }

  /** 静默加载工具注册表与评测：任何一步失败都不打断聊天 */
  async function loadToolMeta() {
    if (toolsRequested) return;
    toolsRequested = true;
    try {
      const [toolsRes, evalRes] = await Promise.allSettled([getAiTools(), getAiEval()]);
      if (toolsRes.status === 'fulfilled') {
        const raw: any = toolsRes.value;
        const payload = raw && typeof raw === 'object' && 'tools' in raw ? raw : raw?.result || {};
        const list = Array.isArray(payload.tools) ? payload.tools : [];
        tools.value = list.filter((t: any) => t && t.name && t.label);
      }
      if (evalRes.status === 'fulfilled') {
        const raw: any = evalRes.value;
        const payload = raw && typeof raw === 'object' && 'cases' in raw ? raw : raw?.result || null;
        evalData.value = payload && Array.isArray(payload.cases) ? payload : null;
      }
    } catch {
      // 静默：接口不存在或失败时隐藏面板即可
    }
  }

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
      const trace = data.tool && typeof data.tool === 'object' && data.tool.label ? (data.tool as AiToolTrace) : undefined;
      dataMessages.value.push({
        role: 'bot',
        text: data.answer || '没有拿到回答，请稍后再试。',
        items: data.items || [],
        tool: trace,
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

  /** 多轮会话 id（未填写个人 Key、走服务端默认模型时复用，保证追问有上下文） */
  let policyConvId = '';

  /** 最近几轮对话上下文：只带「有问有答」的完整轮次，最多 4 轮 / 8 条 */
  function policyHistory(): { role: 'user' | 'assistant'; content: string }[] {
    const turns: { role: 'user' | 'assistant'; content: string }[] = [];
    let pending: string | null = null;
    for (const m of policyMessages.value) {
      const text = (m.text || '').trim();
      if (!text || m.error || text === '正在思考…' || text.startsWith('我是制度问答助手')) continue;
      if (m.role === 'user') {
        // 上一问没拿到回答时，只保留最新的提问
        pending = text;
      } else if (pending) {
        turns.push({ role: 'user', content: pending }, { role: 'assistant', content: text });
        pending = null;
      }
    }
    return turns.slice(-8);
  }

  async function sendPolicy(q: string) {
    const history = policyHistory();
    const usedPersonalKey = !!policyCfg.value.apiKey;
    policyMessages.value.push({ role: 'user', text: q });
    const bot: Message = { role: 'bot', text: '正在思考…' };
    policyMessages.value.push(bot);
    policyLoading.value = true;
    streaming.value = false;
    scrollBottom();
    try {
      if (usedPersonalKey) {
        const cfg = policyCfg.value;
        const res: any = await askAiPolicy({
          question: q,
          apiKey: cfg.apiKey,
          baseUrl: cfg.baseUrl || undefined,
          model: cfg.model || undefined,
          history,
        });
        if (res && res.success === false) {
          throw new Error(res.message || '模型服务请求失败');
        }
        const data = res?.result ?? res ?? {};
        if (!data.answer) {
          throw new Error('模型没有返回内容，请换个问法重试');
        }
        bot.text = data.answer;
      } else {
        await sendPolicyViaServer(q, bot);
      }
    } catch (e: any) {
      const detail = e?.response?.data?.message || e?.message || '请求失败';
      bot.text = usedPersonalKey
        ? `制度问答暂时不可用（${detail}）。可以点击上方「更换 / 清除 Key」检查后重试，或切到「业务查询」查规则。`
        : `制度问答需要可用的模型服务（${detail}）。请点击上方「设置 API Key」填写你自己的 DeepSeek Key（仅保存在本机浏览器）；也可以先切到「业务查询」查规则。`;
      bot.error = true;
    } finally {
      policyLoading.value = false;
      streaming.value = false;
      scrollBottom();
    }
  }

  /** 未填写个人 Key 时：沿用服务端 airag 应用（服务端配置了默认模型时可直接使用） */
  async function sendPolicyViaServer(q: string, bot: Message) {
    const base = (import.meta as any).env?.VITE_GLOB_API_URL || '/jeecgboot';
    const token = getToken();
    let acc = '';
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
      throw new Error('服务端默认模型不可用（HTTP ' + res.status + '）');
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
      throw new Error('模型没有返回内容');
    }
  }

  onMounted(() => {
    loadPolicyCfg();
    scrollBottom();
    loadToolMeta();
  });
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

  /* ================================================================
     v2.0 智能助手：工具注册表 / 评测条 / 单轮工具轨迹
     ================================================================ */
  .eqai__tools {
    flex: none;
    min-width: 0;
    border-bottom: 1px solid var(--eq-line);
    background: var(--eq-surface);
  }
  .eqai__tools-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    width: 100%;
    padding: 8px 22px;
    border: 0;
    background: transparent;
    color: var(--eq-text);
    font-size: 12px;
    text-align: left;
    cursor: pointer;
    transition: background-color 0.16s ease;
  }
  .eqai__tools-bar:hover {
    background: var(--eq-field);
  }
  .eqai__tools-bar:focus-visible {
    outline: 2px solid var(--eq-teal);
    outline-offset: -2px;
  }
  .eqai__tools-bar-main {
    display: inline-flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
    min-width: 0;
  }
  .eqai__tools-led {
    flex: none;
    width: 6px;
    height: 6px;
    border-radius: 1px;
    background: var(--eq-teal);
    animation: eq-breathe 2.4s ease-in-out infinite;
  }
  .eqai__tools-bar b {
    font-family: var(--eq-mono);
    font-size: 11.5px;
    font-weight: 700;
    color: var(--eq-ink);
    letter-spacing: 0.01em;
    white-space: nowrap;
  }
  .eqai__tools-sep {
    color: var(--eq-line);
  }
  .eqai__tools-eval.is-ok {
    color: var(--eq-ok);
  }
  .eqai__tools-eval.is-warn {
    color: var(--eq-warn);
  }
  .eqai__tools-muted {
    font-size: 11px;
    color: var(--eq-muted);
    white-space: nowrap;
  }
  .eqai__tools-toggle {
    flex: none;
    display: inline-flex;
    align-items: center;
    gap: 5px;
    font-size: 11.5px;
    color: var(--eq-secondary);
    white-space: nowrap;
  }
  .eqai__tools-toggle i {
    display: inline-block;
    font-style: normal;
    transition: transform 0.2s var(--eq-ease-out);
  }
  .eqai__tools-toggle i.is-open {
    transform: rotate(180deg);
  }
  .eqai__tools-body {
    max-height: 300px;
    overflow-y: auto;
    padding: 4px 22px 14px;
    border-top: 1px dashed var(--eq-line-soft);
    animation: eq-fade-in 0.22s ease backwards;
  }
  .eqai__eval {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 5px;
    padding: 9px 0 10px;
  }
  .eqai__eval-label {
    margin-right: 4px;
    font-size: 11px;
    font-weight: 700;
    color: var(--eq-muted);
  }
  .eqai__eval-case {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    max-width: 100%;
    padding: 2px 7px;
    border: 1px solid var(--eq-line-soft);
    border-radius: 3px;
    background: var(--eq-field);
    font-size: 10.5px;
    color: var(--eq-secondary);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqai__eval-case i {
    font-style: normal;
    font-weight: 700;
  }
  .eqai__eval-case.is-pass i {
    color: var(--eq-ok);
  }
  .eqai__eval-case.is-fail {
    border-color: #e3b7b2;
    color: var(--eq-danger);
  }
  .eqai__toolgrid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(min(100%, 240px), 1fr));
    gap: 8px;
  }
  .eqai__tool {
    min-width: 0;
    padding: 9px 10px;
    border: 1px solid var(--eq-line-soft);
    border-radius: 4px;
    background: var(--eq-field);
    animation: eq-rise-in 0.4s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 26ms + 40ms);
  }
  .eqai__tool-head {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
  }
  .eqai__tool-name {
    padding: 1px 5px;
    border-radius: 2px;
    background: var(--eq-ink);
    color: var(--eq-lime);
    font-family: var(--eq-mono);
    font-size: 10px;
  }
  .eqai__tool-label {
    font-size: 12px;
    font-weight: 700;
    color: var(--eq-ink);
  }
  .eqai__tool-ro {
    margin-left: auto;
    padding: 1px 5px;
    border: 1px solid var(--eq-line);
    border-radius: 2px;
    font-size: 9.5px;
    color: var(--eq-muted);
  }
  .eqai__tool-desc {
    margin: 5px 0 0;
    font-size: 11.5px;
    line-height: 1.6;
    color: var(--eq-secondary);
    word-break: break-word;
  }
  .eqai__tool-samples {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
    margin-top: 6px;
  }
  .eqai__tool-sample {
    padding: 2px 7px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-surface);
    color: var(--eq-teal);
    font-size: 10.5px;
    cursor: pointer;
    transition: border-color 0.16s ease, background-color 0.16s ease, transform 0.14s var(--eq-ease-out);
  }
  .eqai__tool-sample:hover:not(:disabled) {
    border-color: var(--eq-teal);
    background: var(--eq-teal-soft);
  }
  .eqai__tool-sample:active:not(:disabled) {
    transform: scale(0.96);
  }
  .eqai__tool-sample:disabled {
    opacity: 0.5;
    cursor: default;
  }
  .eqai__trace {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 10px;
    padding-top: 8px;
    border-top: 1px dashed var(--eq-line-soft);
  }
  .eqai__trace-tag {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    padding: 2px 8px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    font-family: var(--eq-mono);
    font-size: 10px;
    color: var(--eq-secondary);
    white-space: nowrap;
  }
  .eqai__trace-tag i {
    width: 5px;
    height: 5px;
    border-radius: 1px;
    background: var(--eq-teal);
    animation: eq-breathe 2.2s ease-in-out infinite;
  }
  .eqai__trace-name {
    font-family: var(--eq-mono);
    font-size: 9.5px;
    color: var(--eq-muted);
  }
  @media (max-width: 900px) {
    .eqai__tools-bar {
      flex-wrap: wrap;
      padding: 8px 14px;
    }
    .eqai__tools-body {
      padding: 4px 14px 12px;
    }
    .eqai__trace-tag {
      white-space: normal;
    }
  }

  html[data-theme='dark'] {
    .eqai__tool-name {
      background: var(--eq-lime);
      color: #0e1512;
    }
    .eqai__tools-eval.is-ok {
      color: #6fd0a6;
    }
    .eqai__tools-eval.is-warn {
      color: #f0c07a;
    }
    .eqai__eval-case.is-pass i {
      color: #6fd0a6;
    }
    .eqai__tool-sample {
      color: #8ed7ce;
    }
  }

  /* ---------- 制度问答：个人 API Key 状态条 ---------- */
  .eqai__policybar {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    padding: 8px 22px;
    border-bottom: 1px solid var(--eq-line);
    background: var(--eq-surface);
    font-size: 12px;
  }
  .eqai__policybar-main {
    display: inline-flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
    min-width: 0;
  }
  .eqai__policybar-led {
    flex: none;
    width: 6px;
    height: 6px;
    border-radius: 1px;
    background: var(--eq-warn);
  }
  .eqai__policybar.is-ready .eqai__policybar-led {
    background: var(--eq-ok);
    animation: eq-breathe 2.4s ease-in-out infinite;
  }
  .eqai__policybar-main b {
    font-family: var(--eq-mono);
    font-size: 11.5px;
    font-weight: 700;
    color: var(--eq-ink);
    white-space: nowrap;
  }
  .eqai__policybar-sep {
    color: var(--eq-line);
  }
  .eqai__policybar-val {
    color: var(--eq-muted);
    overflow-wrap: anywhere;
  }
  .eqai__policybar-val.is-on {
    font-family: var(--eq-mono);
    font-size: 11.5px;
    color: var(--eq-teal);
  }
  .eqai__policybar-actions {
    flex: none;
  }
  .eqai__policybar-btn {
    padding: 5px 12px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    color: var(--eq-ink);
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
    transition: background-color 0.16s ease, border-color 0.16s ease, transform 0.16s ease;
  }
  .eqai__policybar-btn:hover {
    background: var(--eq-teal-soft);
    border-color: var(--eq-teal);
  }
  .eqai__policybar-btn:active {
    transform: scale(0.97);
  }
  .eqai__policybar-btn:focus-visible {
    outline: 2px solid var(--eq-teal);
    outline-offset: 1px;
  }

  /* ---------- 个人 API Key 设置弹窗（Teleport 到 body，仍带 scoped 属性） ---------- */
  .eqai-key {
    position: fixed;
    inset: 0;
    z-index: 2200;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 20px;
    background: rgba(9, 17, 14, 0.58);
    animation: eqai-key-fade 0.18s ease-out backwards;
  }
  .eqai-key__panel {
    width: min(480px, 100%);
    max-height: calc(100vh - 40px);
    overflow-y: auto;
    padding: 20px 22px 18px;
    background: var(--eq-surface);
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    box-shadow: 0 22px 60px rgba(0, 0, 0, 0.28);
    animation: eqai-key-pop 0.22s cubic-bezier(0.215, 0.61, 0.355, 1) backwards;
  }
  .eqai-key__head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
  }
  .eqai-key__eyebrow {
    display: block;
    margin-bottom: 4px;
    font-family: var(--eq-mono);
    font-size: 10px;
    letter-spacing: 0.14em;
    color: var(--eq-teal);
  }
  .eqai-key__title {
    margin: 0;
    font-size: 17px;
    font-weight: 750;
    color: var(--eq-ink);
  }
  .eqai-key__x {
    flex: none;
    width: 28px;
    height: 28px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    color: var(--eq-secondary);
    font-size: 18px;
    line-height: 1;
    cursor: pointer;
  }
  .eqai-key__x:hover {
    border-color: var(--eq-teal);
    color: var(--eq-ink);
  }
  .eqai-key__desc {
    margin: 12px 0 14px;
    font-size: 12.5px;
    line-height: 1.65;
    color: var(--eq-secondary);

    b {
      color: var(--eq-ink);
      font-weight: 650;
    }
  }
  .eqai-key__field {
    display: block;
    margin-bottom: 12px;
  }
  .eqai-key__label {
    display: block;
    margin-bottom: 5px;
    font-size: 12px;
    font-weight: 600;
    color: var(--eq-text);

    i {
      color: var(--eq-danger);
      font-style: normal;
    }
  }
  .eqai-key__secret {
    position: relative;
  }
  .eqai-key__secret .eqai-key__input {
    padding-right: 58px;
  }
  .eqai-key__input {
    display: block;
    width: 100%;
    height: 38px;
    padding: 0 11px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    color: var(--eq-ink);
    font-size: 13px;
    font-family: var(--eq-mono);
    outline: none;
    transition: border-color 0.16s ease, box-shadow 0.16s ease;

    &::placeholder {
      color: var(--eq-muted);
      opacity: 0.75;
    }
    &:focus {
      border-color: var(--eq-teal);
      box-shadow: 0 0 0 3px var(--eq-teal-soft);
    }
  }
  .eqai-key__eye {
    position: absolute;
    top: 50%;
    right: 6px;
    transform: translateY(-50%);
    padding: 4px 7px;
    border: 0;
    border-radius: 2px;
    background: transparent;
    color: var(--eq-teal);
    font-size: 11.5px;
    font-weight: 600;
    cursor: pointer;
  }
  .eqai-key__eye:hover {
    background: var(--eq-teal-soft);
  }
  .eqai-key__adv-toggle {
    margin: 2px 0 10px;
    padding: 0;
    border: 0;
    background: transparent;
    color: var(--eq-teal);
    font-size: 12px;
    font-weight: 600;
    cursor: pointer;
  }
  .eqai-key__adv {
    padding: 11px 12px 2px;
    margin-bottom: 4px;
    border: 1px dashed var(--eq-line);
    border-radius: 4px;
    background: var(--eq-surface-2);
  }
  .eqai-key__hint {
    margin: 0 0 10px;
    font-size: 11.5px;
    line-height: 1.6;
    color: var(--eq-muted);
  }
  .eqai-key__err {
    margin: 6px 0 0;
    padding: 7px 10px;
    border-radius: 3px;
    background: rgba(193, 53, 43, 0.1);
    border: 1px solid rgba(193, 53, 43, 0.35);
    color: var(--eq-danger);
    font-size: 12px;
    line-height: 1.5;
  }
  .eqai-key__foot {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 16px;
  }
  .eqai-key__spacer {
    flex: 1;
  }
  .eqai-key__btn {
    padding: 7px 14px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    color: var(--eq-ink);
    font-size: 12.5px;
    font-weight: 600;
    cursor: pointer;
    transition: background-color 0.16s ease, border-color 0.16s ease, transform 0.16s ease;
  }
  .eqai-key__btn:hover {
    border-color: var(--eq-teal);
    background: var(--eq-teal-soft);
  }
  .eqai-key__btn:active {
    transform: scale(0.97);
  }
  .eqai-key__btn:focus-visible {
    outline: 2px solid var(--eq-teal);
    outline-offset: 1px;
  }
  .eqai-key__btn--primary {
    background: var(--eq-ink);
    border-color: var(--eq-ink);
    color: var(--eq-lime);
  }
  .eqai-key__btn--primary:hover {
    background: var(--eq-petrol-2);
    border-color: var(--eq-petrol-2);
    color: var(--eq-lime);
  }
  .eqai-key__btn--danger {
    color: var(--eq-danger);
    border-color: rgba(193, 53, 43, 0.4);
  }
  .eqai-key__btn--danger:hover {
    background: rgba(193, 53, 43, 0.1);
    border-color: var(--eq-danger);
  }
  @keyframes eqai-key-fade {
    from {
      opacity: 0;
    }
    to {
      opacity: 1;
    }
  }
  @keyframes eqai-key-pop {
    from {
      opacity: 0;
      transform: translateY(10px) scale(0.985);
    }
    to {
      opacity: 1;
      transform: translateY(0) scale(1);
    }
  }
  @media (max-width: 700px) {
    .eqai__policybar {
      flex-wrap: wrap;
      padding: 8px 14px;
    }
    .eqai__policybar-actions {
      width: 100%;
    }
    .eqai__policybar-btn {
      width: 100%;
    }
    .eqai-key {
      padding: 12px;
      align-items: flex-end;
    }
    .eqai-key__panel {
      padding: 16px 15px 14px;
      max-height: calc(100vh - 24px);
    }
  }
</style>
