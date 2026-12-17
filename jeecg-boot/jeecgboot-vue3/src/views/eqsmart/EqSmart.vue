<template>
  <div class="eqsr">
    <!-- 页头：深绿仪表带 + 扫描光带 -->
    <section class="eqsr-hero">
      <i class="eqsr-hero__scan" aria-hidden="true"></i>
      <div class="eqsr-hero__inner">
        <div class="eqsr-hero__copy">
          <span class="eqsr-hero__eyebrow"><i></i>LABSHARE / 智配引擎 · SMART MATCH</span>
          <h1 class="eqsr-hero__title">智配方案</h1>
          <p class="eqsr-hero__sub">说需求 · 自动配设备与场地</p>
        </div>
        <div class="eqsr-hero__pills" aria-hidden="true">
          <span class="eqsr-hero__pill">6 大场景模板</span>
          <span class="eqsr-hero__pill">实时库存 × 场地排程</span>
          <span class="eqsr-hero__pill">缺口提示 × 同类替代</span>
        </div>
      </div>
    </section>

    <!-- 需求编排区：6 场景卡 + 时间/人数条 -->
    <section class="eqsr-panel eqsr-composer">
      <header class="eqsr-panel__head eqsr-panel__head--plain">
        <div>
          <h2 class="eqsr-panel__title">需求编排</h2>
          <p class="eqsr-panel__sub">先选实验场景，再定日期、时段与人数，一键生成设备组合与场地建议</p>
        </div>
        <span class="eqsr-panel__tag">STEP 01</span>
      </header>

      <!-- 场景加载 / 失败 -->
      <div v-if="scenesLoading && !scenes.length" class="eqsr-scenes-state">
        <span class="eqsr-scenes-state__spin" aria-hidden="true"></span>
        <span>正在读取场景模板…</span>
      </div>
      <div v-else-if="scenesError && !scenes.length" class="eqsr-alert" role="alert">
        <span class="eqsr-alert__mark" aria-hidden="true">!</span>
        <div class="eqsr-alert__body">
          <b>场景模板加载失败</b>
          <p>{{ scenesError }}</p>
        </div>
        <button type="button" @click="loadScenes">重试</button>
      </div>
      <div v-else-if="!scenesLoading && !scenes.length" class="eqsr-scenes-state">
        <span>暂无可用场景模板</span>
      </div>

      <!-- 6 个场景卡 -->
      <div v-if="scenes.length" class="eqsr-scenes" role="listbox" aria-label="实验场景模板">
        <button
          v-for="(s, i) in scenes"
          :key="s.key"
          type="button"
          role="option"
          :aria-selected="sceneKey === s.key"
          :class="['eqsr-scene', { 'is-on': sceneKey === s.key }]"
          :style="{ '--i': i }"
          @click="sceneKey = s.key"
        >
          <span class="eqsr-scene__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
              <path v-for="(d, di) in iconFor(s)" :key="di" :d="d" />
            </svg>
          </span>
          <span class="eqsr-scene__body">
            <span class="eqsr-scene__name">{{ s.name }}</span>
            <span class="eqsr-scene__desc">{{ s.desc || '—' }}</span>
            <span class="eqsr-scene__items">
              <em v-for="it in s.items || []" :key="it.name">{{ it.name }}<i>×{{ it.need }}</i></em>
            </span>
          </span>
          <span class="eqsr-scene__pick" aria-hidden="true"></span>
        </button>
      </div>

      <!-- 日期 / 时段 / 人数 / 生成 -->
      <div class="eqsr-form">
        <label class="eqsr-field eqsr-field--date">
          <span class="eqsr-field__label">使用日期</span>
          <input v-model="date" type="date" class="eqsr-input" :min="todayStr" :disabled="loading" aria-label="使用日期" />
        </label>
        <label class="eqsr-field eqsr-field--time">
          <span class="eqsr-field__label">开始时间</span>
          <input v-model="start" type="time" class="eqsr-input" :disabled="loading" aria-label="开始时间" />
        </label>
        <label class="eqsr-field eqsr-field--time">
          <span class="eqsr-field__label">结束时间</span>
          <input v-model="end" type="time" class="eqsr-input" :disabled="loading" aria-label="结束时间" />
        </label>
        <label class="eqsr-field eqsr-field--num">
          <span class="eqsr-field__label">人数</span>
          <input
            v-model.number="people"
            type="number"
            class="eqsr-input"
            min="1"
            max="999"
            step="1"
            inputmode="numeric"
            :disabled="loading"
            aria-label="人数"
          />
        </label>
        <button type="button" class="eqsr-go" :disabled="loading || scenesLoading || !sceneKey" @click="generate">
          <span v-if="loading" class="eqsr-go__spin" aria-hidden="true"></span>
          <span>{{ loading ? '正在匹配…' : '生成方案' }}</span>
          <i v-if="!loading" aria-hidden="true">→</i>
        </button>
      </div>
      <p v-if="formError" class="eqsr-formerr" role="alert">{{ formError }}</p>
      <p v-if="loading && result" class="eqsr-recalc">正在按新条件重新计算，旧方案暂时保留…</p>
    </section>

    <!-- 匹配失败提示（不白屏，可重试） -->
    <div v-if="matchError" class="eqsr-alert eqsr-alert--match" role="alert">
      <span class="eqsr-alert__mark" aria-hidden="true">!</span>
      <div class="eqsr-alert__body">
        <b>方案生成失败</b>
        <p>{{ matchError }}</p>
      </div>
      <button type="button" :disabled="loading" @click="generate">重试</button>
    </div>

    <!-- 首次匹配中的占位 -->
    <div v-if="loading && !result" class="eqsr-loading">
      <span class="eqsr-loading__bar" aria-hidden="true"><i></i></span>
      <p>正在匹配设备库存与场地排程…</p>
    </div>

    <!-- 未生成：引导空状态 + 示例场景 -->
    <section v-else-if="!result" class="eqsr-empty">
      <svg class="eqsr-empty__art" viewBox="0 0 240 120" fill="none" stroke="currentColor" stroke-width="1.4" aria-hidden="true">
        <circle class="orbit" cx="120" cy="60" r="40" stroke-dasharray="4 6" />
        <circle cx="120" cy="60" r="19" />
        <circle cx="120" cy="60" r="4" fill="currentColor" />
        <path d="M120 20v10M120 90v10M80 60H68M172 60h-12" />
        <circle class="node node--a" cx="120" cy="20" r="4.5" />
        <circle class="node" cx="160" cy="60" r="4.5" />
        <circle class="node" cx="120" cy="100" r="4.5" />
        <circle class="node" cx="80" cy="60" r="4.5" />
      </svg>
      <h3>说出需求，一键生成资源方案</h3>
      <p>选择上方的实验场景，填好日期、时段与人数，系统会按实时设备可借量与场地排程，给出设备组合、缺口替代与场地推荐。</p>
      <div class="eqsr-empty__examples">
        <button
          v-for="ex in examples"
          :key="ex.key"
          type="button"
          :disabled="!scenes.some((s) => s.key === ex.key)"
          @click="useExample(ex)"
        >
          {{ ex.label }}
        </button>
      </div>
    </section>

    <!-- 结果区 -->
    <section v-if="result" :key="resultKey" class="eqsr-result">
      <!-- 总分环 + 结论 + 摘要 -->
      <div class="eqsr-overview" :class="`is-${tone}`">
        <i class="eqsr-overview__scan" aria-hidden="true"></i>
        <div class="eqsr-ring">
          <svg viewBox="0 0 120 120" aria-hidden="true">
            <circle class="eqsr-ring__track" cx="60" cy="60" r="52" fill="none" stroke-width="9" />
            <circle
              class="eqsr-ring__val"
              cx="60"
              cy="60"
              r="52"
              fill="none"
              stroke-width="9"
              stroke-linecap="round"
              transform="rotate(-90 60 60)"
              :stroke-dasharray="ringDash"
            />
          </svg>
          <div class="eqsr-ring__center">
            <b><EqCountUp :value="score" :delay="160" :duration="960" /></b>
            <span>综合得分</span>
          </div>
        </div>
        <div class="eqsr-overview__main">
          <div class="eqsr-overview__top">
            <span class="eqsr-verdict">{{ plan.verdict || '—' }}</span>
            <span class="eqsr-overview__req">
              <em>{{ reqInfo.sceneName }}</em>
              <i>·</i>{{ reqInfo.date }} {{ reqInfo.start }}–{{ reqInfo.end }}
              <i>·</i>{{ reqInfo.people }} 人
              <i>·</i>{{ reqInfo.duration }} 小时
            </span>
          </div>
          <p class="eqsr-overview__summary">{{ plan.summary || '已按当前条件生成资源方案' }}</p>
          <div class="eqsr-overview__actions">
            <button type="button" class="eqsr-btn eqsr-btn--lime" @click="go(hallPath)">去设备大厅 →</button>
            <button type="button" class="eqsr-btn" @click="go(bookingPath)">去场地预约 →</button>
          </div>
        </div>
      </div>

      <!-- 设备方案 -->
      <section class="eqsr-panel">
        <header class="eqsr-panel__head">
          <div>
            <h2 class="eqsr-panel__title">设备方案</h2>
            <p class="eqsr-panel__sub">{{ equipSummary }}</p>
          </div>
          <span class="eqsr-panel__tag">EQUIPMENT PLAN</span>
        </header>
        <div v-if="equipmentPlan.length" class="eqsr-equips">
          <article
            v-for="(eq, i) in equipmentPlan"
            :key="eq.id || eq.name || i"
            :class="['eqsr-equip', `is-${eqState(eq)}`]"
            :style="{ '--i': i }"
          >
            <header class="eqsr-equip__head">
              <span class="eqsr-equip__idx">{{ String(i + 1).padStart(2, '0') }}</span>
              <div class="eqsr-equip__title">
                <b :title="eq.name">{{ eq.name }}</b>
                <span :title="`${eq.categoryName || '未分类'}${eq.location ? ' · ' + eq.location : ''}`">
                  {{ eq.categoryName || '未分类' }}<template v-if="eq.location"> · {{ eq.location }}</template>
                </span>
              </div>
              <span class="eqsr-state">{{ stateLabel(eqState(eq)) }}</span>
            </header>

            <div class="eqsr-equip__nums">
              <div>
                <span>需求</span>
                <b><EqCountUp :value="n(eq.need)" :delay="180 + i * 50" :duration="760" /></b>
              </div>
              <div>
                <span>可借</span>
                <b :class="{ 'is-zero': n(eq.available) <= 0 }">
                  <EqCountUp :value="n(eq.available)" :delay="220 + i * 50" :duration="760" />
                </b>
              </div>
              <div>
                <span>总量</span>
                <b><EqCountUp :value="n(eq.total)" :delay="260 + i * 50" :duration="760" /></b>
              </div>
            </div>

            <div class="eqsr-cov">
              <span class="eqsr-cov__label">需求覆盖</span>
              <span class="eqsr-cov__bar">
                <i :style="{ width: covWidth(eq), '--i': i }"></i>
              </span>
              <b class="eqsr-cov__val"><EqCountUp :value="covNum(eq)" suffix="%" :delay="240 + i * 50" :duration="800" /></b>
            </div>

            <p class="eqsr-equip__reason">{{ eq.reason || reasonFallback(eq) }}</p>

            <div v-if="eq.alternatives && eq.alternatives.length" class="eqsr-alts">
              <span class="eqsr-alts__label">同类替代</span>
              <span
                v-for="(alt, ai) in eq.alternatives"
                :key="alt.id || alt.name || ai"
                class="eqsr-alt"
                :title="alt.reason || ''"
              >
                <b>{{ alt.name }}</b>
                <em>可借 {{ n(alt.available) }}/{{ n(alt.total) }}</em>
                <i v-if="alt.location">{{ alt.location }}</i>
              </span>
            </div>
          </article>
        </div>
        <p v-else class="eqsr-emptyline">该场景暂无对应设备条目</p>
      </section>

      <!-- 场地推荐 -->
      <section class="eqsr-panel">
        <header class="eqsr-panel__head">
          <div>
            <h2 class="eqsr-panel__title">场地推荐</h2>
            <p class="eqsr-panel__sub">
              {{ roomPlan.length ? `共 ${roomPlan.length} 个可用场地 · 按匹配分从高到低` : '该时段暂无满足条件的场地' }}
            </p>
          </div>
          <span class="eqsr-panel__tag">ROOM PLAN</span>
        </header>

        <div v-if="roomPlan.length" class="eqsr-rooms">
          <article v-for="(rm, i) in roomPlan" :key="rm.id || rm.name || i" class="eqsr-room" :style="{ '--i': i }">
            <header class="eqsr-room__head">
              <span class="eqsr-room__rank">{{ String(i + 1).padStart(2, '0') }}</span>
              <div class="eqsr-room__title">
                <b :title="rm.name">{{ rm.name }}</b>
                <span :title="`${rm.building || '—'} · ${floorText(rm.floorNo)} · 容量 ${rm.capacity ?? '—'} 人 · 开放 ${rm.openStart || '—'}–${rm.openEnd || '—'}`">
                  {{ rm.building || '—' }} · {{ floorText(rm.floorNo) }} · 容量 {{ rm.capacity ?? '—' }} 人 · 开放
                  {{ rm.openStart || '—' }}–{{ rm.openEnd || '—' }}
                </span>
              </div>
              <div class="eqsr-room__score">
                <b><EqCountUp :value="n(rm.score)" :delay="160 + i * 70" :duration="820" /></b>
                <span>匹配分</span>
              </div>
              <span :class="['eqsr-fit', `is-${rm.fit || 'good'}`]">{{ fitLabel(rm.fit) }}</span>
            </header>

            <ul v-if="rm.reasons && rm.reasons.length" class="eqsr-room__reasons">
              <li v-for="(r, ri) in rm.reasons" :key="ri">
                <i aria-hidden="true"></i><span>{{ r }}</span>
              </li>
            </ul>

            <footer class="eqsr-room__foot">
              <span class="eqsr-room__meta">今日预约 <b>{{ n(rm.todayBookings) }}</b> 单</span>
              <span class="eqsr-room__meta">今日利用率 <b>{{ n(rm.utilization) }}%</b></span>
              <button type="button" class="eqsr-room__go" @click="go(bookingPath)">预约此场地 →</button>
            </footer>
          </article>
        </div>

        <div v-else class="eqsr-noroom">
          <span class="eqsr-noroom__mark" aria-hidden="true">!</span>
          <div>
            <b>该时段无满足人数与开放时段的可用场地</b>
            <p>可尝试缩短时长、调整时段或减少人数后重新生成方案。</p>
          </div>
        </div>
      </section>

      <!-- 提示 -->
      <section class="eqsr-panel eqsr-tips">
        <header class="eqsr-panel__head">
          <div>
            <h2 class="eqsr-panel__title">使用提示</h2>
            <p class="eqsr-panel__sub">结合本次方案自动生成 {{ tipsList.length }} 条提示</p>
          </div>
          <span class="eqsr-panel__tag">TIPS</span>
        </header>
        <ul v-if="tipsList.length" class="eqsr-tips__list">
          <li v-for="(t, i) in tipsList" :key="i" :style="{ '--i': i }">
            <span class="eqsr-tips__idx">{{ String(i + 1).padStart(2, '0') }}</span>
            <span>{{ t }}</span>
          </li>
        </ul>
        <p v-else class="eqsr-emptyline">暂无额外提示</p>
      </section>
    </section>
  </div>
</template>

<script lang="ts" name="eqsmart" setup>
  /**
   * EqSmart —— 智配方案（v2.0 智慧共享中枢）
   * 说出场景 / 时间 / 人数，自动生成「设备组合 + 场地推荐 + 缺口与替代」方案卡。
   * 数据：GET /eqsmart/eqSmart/scenes、GET /eqsmart/eqSmart/match
   */
  import { computed, onMounted, ref } from 'vue';
  import { useRouter } from 'vue-router';
  import EqCountUp from '/@/views/equipment/components/EqCountUp.vue';
  import {
    getSmartScenes,
    matchSmart,
    type SmartEquipmentPlan,
    type SmartMatchResult,
    type SmartRoomPlan,
    type SmartScene,
  } from './EqSmart.api';

  const router = useRouter();

  // ---------- 表单状态 ----------
  const scenes = ref<SmartScene[]>([]);
  const scenesLoading = ref(false);
  const scenesError = ref('');
  const sceneKey = ref('');
  const date = ref('');
  const start = ref('09:00');
  const end = ref('12:00');
  const people = ref<number>(20);
  const formError = ref('');

  // ---------- 结果状态 ----------
  const loading = ref(false);
  const matchError = ref('');
  const result = ref<SmartMatchResult | null>(null);
  const resultKey = ref(0);
  const lastQuery = ref<{ scene: string; date: string; start: string; end: string; people: number } | null>(null);

  const todayStr = computed(() => dateKey(new Date()));

  const plan = computed<SmartMatchResult>(() => result.value || {});
  const equipmentPlan = computed<SmartEquipmentPlan[]>(() => plan.value.equipmentPlan || []);
  const roomPlan = computed<SmartRoomPlan[]>(() => plan.value.roomPlan || []);
  const tipsList = computed<string[]>(() => plan.value.tips || []);
  const score = computed(() => Math.max(0, Math.min(100, Math.round(n(plan.value.score)))));

  /** 结论色调：优先用后端 verdictTone，缺失时按口径兜底 */
  const tone = computed<string>(() => {
    const t = String(plan.value.verdictTone || '').toLowerCase();
    if (t === 'ok' || t === 'warn' || t === 'bad') return t;
    const list = equipmentPlan.value;
    const allOk = list.length > 0 && list.every((e) => eqState(e) === 'ok');
    if (allOk && roomPlan.value.length > 0) return 'ok';
    return score.value >= 50 ? 'warn' : 'bad';
  });

  const ringDash = computed(() => {
    const c = 2 * Math.PI * 52;
    const val = (c * score.value) / 100;
    return `${val.toFixed(2)} ${c.toFixed(2)}`;
  });

  const hallPath = computed(() => plan.value.actions?.hallPath || '/equipment-center/eqEquipmentHall');
  const bookingPath = computed(() => plan.value.actions?.bookingPath || '/equipment-center/eqRoomBooking');

  const reqInfo = computed(() => {
    const q: any = plan.value.request || {};
    const f: any = lastQuery.value || {};
    const sk = String(q.sceneKey || f.scene || sceneKey.value || '');
    const sm = String(q.start || f.start || start.value || '');
    const em = String(q.end || f.end || end.value || '');
    const rawDur = q.durationHours !== undefined && q.durationHours !== null ? Number(q.durationHours) : (toMin(em) - toMin(sm)) / 60;
    const du = Number.isFinite(rawDur) && rawDur > 0 ? (Math.round(rawDur * 10) / 10).toString().replace(/\.0$/, '') : '—';
    const peopleVal = q.people !== undefined && q.people !== null ? q.people : f.people !== undefined ? f.people : people.value;
    return {
      sceneName: q.sceneName || sceneNameByKey(sk) || '—',
      date: q.date || f.date || date.value || '—',
      start: sm || '—',
      end: em || '—',
      people: peopleVal ?? '—',
      duration: du,
    };
  });

  const equipSummary = computed(() => {
    const list = equipmentPlan.value;
    if (!list.length) return '暂无设备匹配结果';
    const ok = list.filter((e) => eqState(e) === 'ok').length;
    const short = list.filter((e) => eqState(e) === 'short').length;
    const rest = list.length - ok - short;
    const parts = [`${list.length} 类设备`, `${ok} 类可满足`];
    if (short) parts.push(`${short} 类部分可借`);
    if (rest) parts.push(`${rest} 类缺货或维修`);
    return parts.join(' · ');
  });

  const examples = [
    { label: '嵌入式开发 · 20 人 · 09:00–12:00', key: 'embedded', people: 20, start: '09:00', end: '12:00' },
    { label: '汇报展示 · 30 人 · 14:00–17:00', key: 'showcase', people: 30, start: '14:00', end: '17:00' },
    { label: '网络工程 · 25 人 · 09:00–12:00', key: 'network', people: 25, start: '09:00', end: '12:00' },
  ];

  // ---------- 场景图标（内联 SVG，无外部图标依赖） ----------
  const ICON_LIB: Record<string, string[]> = {
    chip: [
      'M9 3v4',
      'M15 3v4',
      'M9 17v4',
      'M15 17v4',
      'M3 9h4',
      'M3 15h4',
      'M17 9h4',
      'M17 15h4',
      'M7 7h10v10H7z',
      'M10.5 10.5h3v3h-3z',
    ],
    network: [
      'M12 3.2a2.1 2.1 0 1 0 0 4.2a2.1 2.1 0 1 0 0-4.2',
      'M12 7.4v8.2',
      'M5.5 15.6h13',
      'M5.5 15.6v1.8',
      'M18.5 15.6v1.8',
      'M5.5 17.4a2.1 2.1 0 1 0 0 4.2a2.1 2.1 0 1 0 0-4.2',
      'M18.5 17.4a2.1 2.1 0 1 0 0 4.2a2.1 2.1 0 1 0 0-4.2',
    ],
    waveform: ['M2.5 13h3.2', 'M5.7 13L9 5.5l4 13 4-10.5 2 5h4.5'],
    projector: [
      'M3 5.5h18v10H3z',
      'M12 10.5m-2.6 0a2.6 2.6 0 1 0 5.2 0a2.6 2.6 0 1 0-5.2 0',
      'M12 15.5V19',
      'M8.5 19.5h7',
    ],
    cube: ['M12 2.8l8 4.6v9.2l-8 4.6-8-4.6V7.4z', 'M4 7.4l8 4.6 8-4.6', 'M12 12v9.2'],
    scan: ['M4 8V5.2h3', 'M20 8V5.2h-3', 'M4 16v2.8h3', 'M20 16v2.8h-3', 'M4 12h16', 'M12 9.4v5.2'],
    default: ['M4 6h16v12H4z', 'M4 10h16', 'M8 14h6'],
  };
  // 场景 key 兜底映射
  const KEY_ICON: Record<string, string> = {
    embedded: 'chip',
    network: 'network',
    electronics: 'waveform',
    showcase: 'projector',
    maker: 'cube',
    media: 'scan',
  };
  // 后端 icon 字段别名（share / experiment / video / printer / file-text → 本地内联图标）
  const ICON_ALIAS: Record<string, string> = {
    share: 'network',
    experiment: 'waveform',
    video: 'projector',
    printer: 'cube',
    'file-text': 'scan',
  };

  function iconFor(s: SmartScene): string[] {
    const raw = String(s.icon || '').toLowerCase();
    const mapped = ICON_ALIAS[raw] || raw;
    const byIcon = ICON_LIB[mapped];
    if (byIcon) return byIcon;
    const key = KEY_ICON[String(s.key || '').toLowerCase()];
    return (key && ICON_LIB[key]) || ICON_LIB.default;
  }

  // ---------- 通用小工具 ----------
  function n(v: any): number {
    const x = Number(v);
    return Number.isFinite(x) ? x : 0;
  }

  function toMin(t: string): number {
    const parts = String(t || '').split(':');
    const h = Number(parts[0]);
    const m = Number(parts[1]);
    if (!Number.isFinite(h)) return NaN;
    return h * 60 + (Number.isFinite(m) ? m : 0);
  }

  function dateKey(d: Date): string {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  function tomorrowStr(): string {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return dateKey(d);
  }

  function errMsg(e: any): string {
    const detail = e?.response?.data?.message || e?.message;
    return typeof detail === 'string' ? detail : '';
  }

  function sceneNameByKey(key: string): string {
    return scenes.value.find((s) => s.key === key)?.name || '';
  }

  function eqState(eq: SmartEquipmentPlan): string {
    const s = String(eq.state || '');
    if (s === 'ok' || s === 'short' || s === 'empty' || s === 'maintenance') return s;
    const av = n(eq.available);
    const need = n(eq.need) || 1;
    if (av >= need) return 'ok';
    if (av > 0) return 'short';
    return String(eq.status) === '2' ? 'maintenance' : 'empty';
  }

  function stateLabel(s: string): string {
    return (
      ({ ok: '可满足', short: '部分可借', empty: '暂无库存', maintenance: '维修中' } as Record<string, string>)[s] || '待确认'
    );
  }

  function covNum(eq: SmartEquipmentPlan): number {
    if (eq.coverage !== undefined && eq.coverage !== null && eq.coverage !== '') {
      return Math.max(0, Math.min(100, Math.round(n(eq.coverage))));
    }
    const need = n(eq.need);
    if (need <= 0) return 100;
    return Math.max(0, Math.min(100, Math.round((n(eq.available) / need) * 100)));
  }

  function covWidth(eq: SmartEquipmentPlan): string {
    return `${covNum(eq)}%`;
  }

  function reasonFallback(eq: SmartEquipmentPlan): string {
    const st = eqState(eq);
    const av = n(eq.available);
    const need = n(eq.need);
    if (st === 'ok') return `当前可借 ${av} 台，满足本次 ${need} 台需求`;
    if (st === 'short') return `当前可借 ${av} 台，缺 ${Math.max(need - av, 0)} 台，可考虑同类替代`;
    if (st === 'maintenance') return '设备维修中，当前暂无可用库存';
    return '当前暂无可用库存';
  }

  function fitLabel(fit?: string): string {
    return ({ perfect: '完美匹配', good: '合适', tight: '勉强可用' } as Record<string, string>)[String(fit || '')] || '可用';
  }

  function floorText(v: string | number | undefined): string {
    const raw = String(v ?? '').trim();
    if (!raw) return '—';
    return /^\d+$/.test(raw) ? `${raw}F` : raw;
  }

  // ---------- 数据加载 ----------
  async function loadScenes() {
    if (scenesLoading.value) return;
    scenesLoading.value = true;
    scenesError.value = '';
    try {
      const res: any = await getSmartScenes();
      const payload = res && typeof res === 'object' && 'scenes' in res ? res : res?.result || {};
      const list: SmartScene[] = Array.isArray(payload.scenes) ? payload.scenes : [];
      scenes.value = list;
      if (list.length && !list.some((s) => s.key === sceneKey.value)) {
        sceneKey.value = list[0].key;
      }
      if (!date.value) {
        date.value = payload.defaultDate || tomorrowStr();
      }
    } catch (e: any) {
      scenesError.value = errMsg(e) || '接口未就绪或网络异常，请稍后重试';
    } finally {
      scenesLoading.value = false;
    }
  }

  async function generate() {
    if (loading.value) return;
    formError.value = '';
    matchError.value = '';
    const key = sceneKey.value;
    if (!key) {
      formError.value = '请先选择一个实验场景';
      return;
    }
    const p = Math.round(Number(people.value));
    if (!Number.isFinite(p) || p < 1) {
      formError.value = '人数需为不小于 1 的整数';
      return;
    }
    people.value = p;
    if (!date.value) {
      formError.value = '请选择使用日期';
      return;
    }
    if (!start.value || !end.value) {
      formError.value = '请选择开始与结束时间';
      return;
    }
    const sMin = toMin(start.value);
    const eMin = toMin(end.value);
    if (!Number.isFinite(sMin) || !Number.isFinite(eMin) || eMin <= sMin) {
      formError.value = '结束时间需晚于开始时间';
      return;
    }

    loading.value = true;
    try {
      const query = { scene: key, date: date.value, start: start.value, end: end.value, people: p };
      const res: any = await matchSmart(query);
      const payload =
        res && typeof res === 'object' && ('score' in res || 'equipmentPlan' in res || 'verdict' in res)
          ? res
          : res?.result || null;
      if (!payload) throw new Error('未返回匹配结果');
      lastQuery.value = query;
      result.value = payload as SmartMatchResult;
      resultKey.value += 1;
    } catch (e: any) {
      matchError.value = errMsg(e) || '生成方案失败，请稍后重试';
    } finally {
      loading.value = false;
    }
  }

  function useExample(ex: { key: string; people: number; start: string; end: string }) {
    if (!scenes.value.some((s) => s.key === ex.key)) return;
    sceneKey.value = ex.key;
    people.value = ex.people;
    start.value = ex.start;
    end.value = ex.end;
    if (!date.value) date.value = tomorrowStr();
    generate();
  }

  function go(path: string) {
    router.push(path);
  }

  onMounted(() => loadScenes());
</script>

<style scoped lang="less">
  .eqsr {
    max-width: 1440px;
    margin: 0 auto;
    padding: 0 0 8px;
    min-width: 0;
  }

  /* ============================================================
     页头：深绿仪表带
     ============================================================ */
  .eqsr-hero {
    position: relative;
    overflow: hidden;
    margin-bottom: 14px;
    padding: 18px 22px;
    border-radius: 8px;
    background-color: var(--eq-petrol);
    background-image: linear-gradient(rgba(233, 239, 233, 0.05) 1px, transparent 1px),
      linear-gradient(90deg, rgba(233, 239, 233, 0.05) 1px, transparent 1px);
    background-size: 26px 26px;
    color: #e9efe9;
  }

  .eqsr-hero__scan {
    position: absolute;
    top: 0;
    bottom: 0;
    left: 0;
    width: 24%;
    pointer-events: none;
    background: linear-gradient(90deg, transparent, rgba(201, 235, 90, 0.14), transparent);
    animation: eq-scan-band 6.4s var(--eq-ease-io) infinite;
  }

  .eqsr-hero__inner {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
  }

  .eqsr-hero__copy {
    min-width: 0;
  }

  .eqsr-hero__eyebrow {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    margin-bottom: 6px;
    font-family: var(--eq-mono);
    font-size: 10px;
    letter-spacing: 0.16em;
    color: rgba(201, 235, 90, 0.86);

    i {
      width: 6px;
      height: 6px;
      background: var(--eq-lime);
      animation: eq-breathe 2.2s ease-in-out infinite;
    }
  }

  .eqsr-hero__title {
    margin: 0;
    font-size: 23px;
    font-weight: 750;
    letter-spacing: -0.4px;
    line-height: 1.25;
    color: #f2f7f2;
  }

  .eqsr-hero__sub {
    margin: 6px 0 0;
    font-size: 12.5px;
    color: rgba(233, 239, 233, 0.68);
  }

  .eqsr-hero__pills {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    justify-content: flex-end;
    flex: none;
  }

  .eqsr-hero__pill {
    padding: 4px 10px;
    border: 1px solid rgba(233, 239, 233, 0.18);
    border-radius: 3px;
    background: rgba(233, 239, 233, 0.05);
    font-size: 11px;
    color: rgba(233, 239, 233, 0.76);
    white-space: nowrap;
  }

  /* ============================================================
     面板骨架
     ============================================================ */
  .eqsr-panel {
    min-width: 0;
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    background: var(--eq-surface);
  }

  .eqsr-composer {
    margin-bottom: 14px;
    padding: 15px 18px 16px;
  }

  .eqsr-panel__head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    padding: 14px 18px 12px;
    border-bottom: 1px solid var(--eq-line-soft);
  }

  .eqsr-panel__head--plain {
    padding: 0 0 11px;
    border-bottom: 0;
  }

  .eqsr-panel__title {
    display: flex;
    align-items: center;
    gap: 9px;
    margin: 0;
    font-size: 15px;
    font-weight: 750;
    color: var(--eq-ink);
    letter-spacing: -0.1px;

    &::before {
      content: '';
      flex: none;
      width: 7px;
      height: 7px;
      background: var(--eq-ink);
      box-shadow: 3px 3px 0 var(--eq-lime);
    }
  }

  .eqsr-panel__sub {
    margin: 6px 0 0 19px;
    font-size: 12px;
    color: var(--eq-muted);
    line-height: 1.6;
  }

  .eqsr-panel__tag {
    flex: none;
    padding: 3px 8px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    font-family: var(--eq-mono);
    font-size: 9.5px;
    letter-spacing: 0.12em;
    color: var(--eq-muted);
    white-space: nowrap;
  }

  /* ============================================================
     场景卡
     ============================================================ */
  .eqsr-scenes-state {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 9px;
    padding: 26px 12px;
    border: 1px dashed var(--eq-line);
    border-radius: 5px;
    background: var(--eq-field);
    color: var(--eq-muted);
    font-size: 12.5px;
  }

  .eqsr-scenes-state__spin {
    width: 14px;
    height: 14px;
    border: 2px solid var(--eq-line);
    border-top-color: var(--eq-teal);
    border-radius: 50%;
    animation: eq-spin 0.9s linear infinite;
  }

  .eqsr-scenes {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }

  .eqsr-scene {
    position: relative;
    display: flex;
    align-items: flex-start;
    gap: 11px;
    min-width: 0;
    padding: 13px 14px 12px;
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    background: var(--eq-field);
    color: var(--eq-text);
    text-align: left;
    cursor: pointer;
    transition: border-color 0.16s ease, background-color 0.16s ease, transform 0.16s var(--eq-ease-out);
    animation: eq-rise-in 480ms var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 46ms + 70ms);

    &:hover {
      border-color: #9aa8a1;
      background: var(--eq-surface);
      transform: translateY(-2px);
    }

    &:active {
      transform: translateY(-1px) scale(0.988);
    }

    &:focus-visible {
      outline: 2px solid var(--eq-teal);
      outline-offset: 2px;
    }

    &.is-on {
      border-color: var(--eq-ink);
      background: var(--eq-surface);
      box-shadow: inset 0 0 0 1px var(--eq-ink);
    }
  }

  .eqsr-scene__icon {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 38px;
    height: 38px;
    border: 1px solid var(--eq-line-soft);
    border-radius: 5px;
    background: var(--eq-surface-2);
    color: var(--eq-brand);
    transition: background-color 0.18s ease, color 0.18s ease, border-color 0.18s ease;

    svg {
      width: 21px;
      height: 21px;
      display: block;
    }

    .eqsr-scene.is-on & {
      background: var(--eq-ink);
      border-color: var(--eq-ink);
      color: var(--eq-lime);
    }
  }

  .eqsr-scene__body {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  .eqsr-scene__name {
    padding-right: 14px;
    font-size: 13.5px;
    font-weight: 750;
    color: var(--eq-ink);
    line-height: 1.35;
  }

  .eqsr-scene__desc {
    display: -webkit-box;
    overflow: hidden;
    font-size: 11.5px;
    line-height: 1.55;
    color: var(--eq-secondary);
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }

  .eqsr-scene__items {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
    margin-top: 2px;

    em {
      display: inline-flex;
      align-items: baseline;
      gap: 3px;
      padding: 1px 6px;
      border: 1px solid var(--eq-line-soft);
      border-radius: 2px;
      background: var(--eq-surface-2);
      font-style: normal;
      font-size: 10.5px;
      color: var(--eq-secondary);
      white-space: nowrap;

      i {
        font-family: var(--eq-mono);
        font-size: 9.5px;
        font-style: normal;
        color: var(--eq-teal);
      }
    }

    .eqsr-scene.is-on & em {
      border-color: var(--eq-line);
      background: var(--eq-surface);
    }
  }

  .eqsr-scene__pick {
    position: absolute;
    top: 10px;
    right: 10px;
    width: 9px;
    height: 9px;
    border: 1.5px solid var(--eq-line);
    border-radius: 2px;
    background: var(--eq-surface);
    transition: background-color 0.16s ease, border-color 0.16s ease, transform 0.2s var(--eq-ease-spring);

    .eqsr-scene.is-on & {
      border-color: var(--eq-ink);
      background: var(--eq-lime);
      transform: scale(1.15);
    }
  }

  /* ============================================================
     时间 / 人数 / 生成按钮
     ============================================================ */
  .eqsr-form {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-end;
    gap: 10px;
    margin-top: 13px;
    padding-top: 13px;
    border-top: 1px dashed var(--eq-line-soft);
  }

  .eqsr-field {
    display: flex;
    flex-direction: column;
    gap: 4px;
    flex: 1 1 128px;
    min-width: 0;

    &--date {
      flex: 1.3 1 156px;
    }

    &--num {
      flex: 0.7 1 92px;
    }
  }

  .eqsr-field__label {
    font-size: 11px;
    font-weight: 600;
    color: var(--eq-muted);
    letter-spacing: 0.02em;
  }

  .eqsr-input {
    width: 100%;
    min-width: 0;
    height: 38px;
    padding: 0 10px;
    border: 1px solid var(--eq-line);
    border-radius: 4px;
    background: var(--eq-field);
    color: var(--eq-text);
    font-family: var(--eq-num);
    font-size: 13px;
    font-variant-numeric: tabular-nums;
    outline: none;
    transition: border-color 0.16s ease, box-shadow 0.16s ease, background-color 0.16s ease;

    &:hover:not(:disabled) {
      border-color: #9aa8a1;
    }

    &:focus {
      border-color: var(--eq-teal);
      background: var(--eq-surface);
      box-shadow: 0 0 0 3px rgba(20, 101, 95, 0.16);
    }

    &:disabled {
      opacity: 0.65;
    }

    &::-webkit-calendar-picker-indicator {
      opacity: 0.55;
      cursor: pointer;
    }
  }

  .eqsr-go {
    flex: 0 0 auto;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    height: 38px;
    min-width: 150px;
    padding: 0 20px;
    border: 1px solid var(--eq-ink);
    border-radius: 4px;
    background: var(--eq-ink);
    color: var(--eq-lime);
    font-size: 13.5px;
    font-weight: 700;
    letter-spacing: 0.02em;
    cursor: pointer;
    transition: background-color 0.16s ease, transform 0.14s var(--eq-ease-out), opacity 0.16s ease;

    &:hover:not(:disabled) {
      background: var(--eq-petrol);
    }

    &:active:not(:disabled) {
      transform: scale(0.965);
    }

    &:disabled {
      opacity: 0.62;
      cursor: default;
    }

    &:focus-visible {
      outline: 2px solid var(--eq-teal);
      outline-offset: 2px;
    }

    i {
      font-style: normal;
    }
  }

  .eqsr-go__spin {
    width: 13px;
    height: 13px;
    border: 2px solid rgba(201, 235, 90, 0.3);
    border-top-color: var(--eq-lime);
    border-radius: 50%;
    animation: eq-spin 0.8s linear infinite;
  }

  .eqsr-formerr {
    margin: 9px 0 0;
    padding: 7px 10px;
    border-left: 3px solid var(--eq-danger);
    border-radius: 2px;
    background: #f4e3e0;
    color: #8f251d;
    font-size: 12px;
  }

  .eqsr-recalc {
    margin: 9px 0 0;
    font-size: 11.5px;
    color: var(--eq-muted);
  }

  /* ============================================================
     Alert / Loading / Empty
     ============================================================ */
  .eqsr-alert {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    margin-bottom: 14px;
    padding: 12px 14px;
    border: 1px solid #d9ada6;
    border-left: 3px solid var(--eq-danger);
    border-radius: 4px;
    background: #f4e3e0;
    color: #8f251d;
    font-size: 12.5px;

    &--match {
      margin-bottom: 14px;
    }
  }

  .eqsr-alert__mark {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 20px;
    height: 20px;
    border-radius: 3px;
    background: var(--eq-danger);
    color: #fff;
    font-family: var(--eq-mono);
    font-weight: 700;
    font-size: 12px;
  }

  .eqsr-alert__body {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;

    b {
      font-size: 13px;
    }

    p {
      margin: 0;
      line-height: 1.6;
      color: #8f251d;
      opacity: 0.9;
      word-break: break-word;
    }
  }

  .eqsr-alert button {
    flex: none;
    padding: 4px 12px;
    border: 1px solid #c98f87;
    border-radius: 3px;
    background: transparent;
    color: #8f251d;
    font-size: 12px;
    cursor: pointer;
  }

  .eqsr-loading {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 12px;
    margin-bottom: 14px;
    padding: 46px 16px;
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    background: var(--eq-surface);
    color: var(--eq-secondary);
    font-size: 13px;

    p {
      margin: 0;
    }
  }

  .eqsr-loading__bar {
    position: relative;
    width: 190px;
    height: 3px;
    border-radius: 2px;
    background: var(--eq-line-soft);
    overflow: hidden;

    i {
      position: absolute;
      top: 0;
      bottom: 0;
      left: 0;
      width: 40%;
      background: var(--eq-teal);
      animation: eq-scan-band 1.3s linear infinite;
    }
  }

  .eqsr-empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    margin-bottom: 14px;
    padding: 34px 20px 32px;
    border: 1px dashed var(--eq-line);
    border-radius: 6px;
    background: var(--eq-surface);
    text-align: center;

    h3 {
      margin: 2px 0 0;
      font-size: 15px;
      font-weight: 750;
      color: var(--eq-ink);
    }

    p {
      margin: 0;
      max-width: 470px;
      font-size: 12.5px;
      line-height: 1.7;
      color: var(--eq-muted);
    }
  }

  .eqsr-empty__art {
    width: 210px;
    max-width: 66%;
    height: auto;
    margin-bottom: 4px;
    color: var(--eq-line);

    .orbit {
      transform-origin: 120px 60px;
      animation: eqsr-orbit 16s linear infinite;
    }

    .node {
      fill: var(--eq-surface);
      stroke: var(--eq-teal);
    }

    .node--a {
      fill: var(--eq-lime);
      stroke: var(--eq-ink);
    }
  }

  @keyframes eqsr-orbit {
    to {
      transform: rotate(360deg);
    }
  }

  .eqsr-empty__examples {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    justify-content: center;
    margin-top: 10px;

    button {
      padding: 6px 11px;
      border: 1px solid var(--eq-line);
      border-radius: 4px;
      background: var(--eq-field);
      color: var(--eq-text);
      font-size: 12px;
      cursor: pointer;
      transition: border-color 0.16s ease, background-color 0.16s ease, transform 0.14s var(--eq-ease-out);

      &:hover:not(:disabled) {
        border-color: var(--eq-ink);
        background: var(--eq-surface-2);
        transform: translateY(-1px);
      }

      &:disabled {
        opacity: 0.45;
        cursor: default;
      }

      &:focus-visible {
        outline: 2px solid var(--eq-teal);
        outline-offset: 2px;
      }
    }
  }

  /* ============================================================
     结果区：总分环总览
     ============================================================ */
  .eqsr-result {
    display: flex;
    flex-direction: column;
    gap: 14px;
    min-width: 0;
  }

  .eqsr-overview {
    position: relative;
    overflow: hidden;
    display: flex;
    align-items: center;
    gap: 20px;
    padding: 20px 22px;
    border-radius: 8px;
    background-color: var(--eq-petrol);
    background-image: linear-gradient(rgba(233, 239, 233, 0.045) 1px, transparent 1px),
      linear-gradient(90deg, rgba(233, 239, 233, 0.045) 1px, transparent 1px);
    background-size: 26px 26px;
    color: #e9efe9;
    --tone: var(--eq-lime);

    &.is-warn {
      --tone: #f0b45a;
    }

    &.is-bad {
      --tone: #ff8277;
    }
  }

  .eqsr-overview__scan {
    position: absolute;
    top: 0;
    bottom: 0;
    left: 0;
    width: 22%;
    pointer-events: none;
    background: linear-gradient(90deg, transparent, rgba(201, 235, 90, 0.12), transparent);
    animation: eq-scan-band 6.6s var(--eq-ease-io) infinite;
  }

  .eqsr-ring {
    position: relative;
    flex: none;
    width: 128px;
    height: 128px;

    svg {
      display: block;
      width: 100%;
      height: 100%;
    }
  }

  .eqsr-ring__track {
    stroke: rgba(233, 239, 233, 0.14);
  }

  .eqsr-ring__val {
    stroke: var(--tone);
    animation: eq-donut-grow 1000ms var(--eq-ease-out) backwards;
    animation-delay: 140ms;
  }

  .eqsr-ring__center {
    position: absolute;
    inset: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;

    b {
      font-family: var(--eq-num);
      font-size: 34px;
      font-weight: 700;
      line-height: 1;
      color: var(--tone);
      font-variant-numeric: tabular-nums;
    }

    span {
      font-size: 10.5px;
      letter-spacing: 0.04em;
      color: rgba(233, 239, 233, 0.56);
    }
  }

  .eqsr-overview__main {
    flex: 1 1 240px;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 9px;
  }

  .eqsr-overview__top {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px 12px;
  }

  .eqsr-verdict {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 4px 12px;
    border: 1px solid var(--tone);
    border-radius: 3px;
    background: rgba(201, 235, 90, 0.08);
    color: var(--tone);
    font-size: 13px;
    font-weight: 750;
    white-space: nowrap;

    &::before {
      content: '';
      width: 7px;
      height: 7px;
      border-radius: 2px;
      background: var(--tone);
      animation: eq-breathe 1.9s ease-in-out infinite;
    }
  }

  .eqsr-overview__req {
    display: inline-flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 4px 6px;
    font-size: 12px;
    color: rgba(233, 239, 233, 0.68);
    min-width: 0;

    em {
      font-style: normal;
      font-weight: 700;
      color: #f2f7f2;
    }

    i {
      font-style: normal;
      color: rgba(233, 239, 233, 0.3);
    }
  }

  .eqsr-overview__summary {
    margin: 0;
    font-size: 13.5px;
    line-height: 1.75;
    color: rgba(233, 239, 233, 0.9);
    word-break: break-word;
  }

  .eqsr-overview__actions {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 2px;
  }

  .eqsr-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 34px;
    padding: 0 14px;
    border: 1px solid rgba(233, 239, 233, 0.26);
    border-radius: 4px;
    background: rgba(233, 239, 233, 0.06);
    color: #e9efe9;
    font-size: 12.5px;
    font-weight: 600;
    cursor: pointer;
    transition: background-color 0.16s ease, border-color 0.16s ease, transform 0.14s var(--eq-ease-out);

    &:hover {
      border-color: rgba(233, 239, 233, 0.5);
      background: rgba(233, 239, 233, 0.14);
    }

    &:active {
      transform: scale(0.97);
    }

    &:focus-visible {
      outline: 2px solid var(--eq-lime);
      outline-offset: 2px;
    }

    &--lime {
      border-color: var(--eq-lime);
      background: var(--eq-lime);
      color: #12201b;

      &:hover {
        border-color: #d7f270;
        background: #d7f270;
      }
    }
  }

  /* ============================================================
     设备方案卡
     ============================================================ */
  .eqsr-equips {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 420px), 1fr));
    gap: 10px;
    padding: 14px 18px 16px;
  }

  .eqsr-equip {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: 9px;
    min-width: 0;
    padding: 13px 14px 12px;
    border: 1px solid var(--eq-line);
    border-radius: 5px;
    background: var(--eq-field);
    overflow: hidden;
    animation: eq-rise-in 480ms var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 48ms + 90ms);

    &::before {
      content: '';
      position: absolute;
      top: 0;
      bottom: 0;
      left: 0;
      width: 3px;
      background: var(--state, var(--eq-teal));
    }

    &.is-ok {
      --state: var(--eq-ok);
      --cov: var(--eq-ok);
    }

    &.is-short {
      --state: var(--eq-warn);
      --cov: var(--eq-warn);
    }

    &.is-empty,
    &.is-maintenance {
      --state: var(--eq-danger);
      --cov: var(--eq-danger);
    }
  }

  .eqsr-equip__head {
    display: flex;
    align-items: flex-start;
    gap: 9px;
    min-width: 0;
  }

  .eqsr-equip__idx {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    border-radius: 3px;
    background: var(--eq-ink);
    color: var(--eq-lime);
    font-family: var(--eq-mono);
    font-size: 10px;
    font-weight: 700;
  }

  .eqsr-equip__title {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;

    b {
      overflow: hidden;
      font-size: 13.5px;
      font-weight: 700;
      color: var(--eq-ink);
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    span {
      overflow: hidden;
      font-size: 11px;
      color: var(--eq-muted);
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .eqsr-state {
    flex: none;
    padding: 2px 8px;
    border: 1px solid var(--state, var(--eq-line));
    border-radius: 3px;
    background: var(--eq-surface);
    color: var(--state, var(--eq-secondary));
    font-size: 11px;
    font-weight: 700;
    white-space: nowrap;
  }

  .eqsr-equip__nums {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    border: 1px solid var(--eq-line-soft);
    border-radius: 4px;
    background: var(--eq-surface);
    overflow: hidden;

    > div {
      display: flex;
      flex-direction: column;
      gap: 1px;
      min-width: 0;
      padding: 7px 10px;
      border-left: 1px solid var(--eq-line-soft);
    }

    > div:first-child {
      border-left: 0;
    }

    span {
      font-size: 10.5px;
      color: var(--eq-muted);
    }

    b {
      font-family: var(--eq-num);
      font-size: 17px;
      font-weight: 650;
      line-height: 1.2;
      color: var(--eq-text);
      font-variant-numeric: tabular-nums;

      &.is-zero {
        color: var(--eq-danger);
      }
    }
  }

  .eqsr-cov {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 11px;
    color: var(--eq-muted);
  }

  .eqsr-cov__label {
    flex: none;
  }

  .eqsr-cov__bar {
    flex: 1;
    min-width: 20px;
    height: 5px;
    border-radius: 1px;
    background: var(--eq-line-soft);
    overflow: hidden;

    i {
      display: block;
      height: 100%;
      border-radius: 1px;
      background: var(--cov, var(--eq-teal));
      transform-origin: left center;
      animation: eq-bar-grow-x 720ms var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 48ms + 220ms);
    }
  }

  .eqsr-cov__val {
    flex: none;
    font-family: var(--eq-num);
    font-size: 12px;
    font-weight: 650;
    color: var(--eq-text);
    font-variant-numeric: tabular-nums;
  }

  .eqsr-equip__reason {
    margin: 0;
    font-size: 12px;
    line-height: 1.6;
    color: var(--eq-secondary);
    word-break: break-word;
  }

  .eqsr-alts {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 5px;
    padding-top: 8px;
    border-top: 1px dashed var(--eq-line-soft);
  }

  .eqsr-alts__label {
    flex: none;
    margin-right: 2px;
    font-size: 10.5px;
    font-weight: 650;
    color: var(--eq-teal);
  }

  .eqsr-alt {
    display: inline-flex;
    align-items: baseline;
    gap: 5px;
    padding: 2px 7px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-surface);
    font-size: 11px;

    b {
      font-weight: 650;
      color: var(--eq-ink);
    }

    em {
      font-style: normal;
      font-family: var(--eq-num);
      font-size: 10.5px;
      color: var(--eq-ok);
    }

    i {
      font-style: normal;
      font-size: 10px;
      color: var(--eq-muted);
    }
  }

  /* ============================================================
     场地推荐卡
     ============================================================ */
  .eqsr-rooms {
    display: flex;
    flex-direction: column;
    gap: 10px;
    padding: 14px 18px 16px;
  }

  .eqsr-room {
    min-width: 0;
    padding: 13px 14px 12px;
    border: 1px solid var(--eq-line);
    border-radius: 5px;
    background: var(--eq-field);
    animation: eq-rise-in 480ms var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 54ms + 110ms);
  }

  .eqsr-room__head {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 9px 10px;
    min-width: 0;
  }

  .eqsr-room__rank {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border-radius: 4px;
    background: var(--eq-ink);
    color: var(--eq-lime);
    font-family: var(--eq-mono);
    font-size: 10.5px;
    font-weight: 700;
  }

  .eqsr-room__title {
    flex: 1 1 190px;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;

    b {
      overflow: hidden;
      font-size: 13.5px;
      font-weight: 700;
      color: var(--eq-ink);
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    span {
      overflow: hidden;
      font-size: 11px;
      color: var(--eq-muted);
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }

  .eqsr-room__score {
    flex: none;
    display: flex;
    align-items: baseline;
    gap: 4px;

    b {
      font-family: var(--eq-num);
      font-size: 22px;
      font-weight: 700;
      line-height: 1;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;
    }

    span {
      font-size: 10px;
      color: var(--eq-muted);
    }
  }

  .eqsr-fit {
    flex: none;
    padding: 2px 8px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-surface);
    font-size: 11px;
    font-weight: 650;
    color: var(--eq-secondary);
    white-space: nowrap;

    &.is-perfect {
      color: var(--eq-ok);
      border-color: #b7d8c6;
      background: #e6f2ec;
    }

    &.is-good {
      color: var(--eq-brand);
      border-color: #bcd8d3;
      background: var(--eq-teal-soft);
    }

    &.is-tight {
      color: var(--eq-warn);
      border-color: #ddc69e;
      background: #f3ead7;
    }
  }

  .eqsr-room__reasons {
    display: flex;
    flex-direction: column;
    gap: 4px;
    margin: 9px 0 0;
    padding: 8px 10px;
    list-style: none;
    border: 1px solid var(--eq-line-soft);
    border-radius: 4px;
    background: var(--eq-surface);

    li {
      display: flex;
      align-items: flex-start;
      gap: 7px;
      min-width: 0;
      font-size: 12px;
      line-height: 1.6;
      color: var(--eq-text);
    }

    li i {
      flex: none;
      width: 6px;
      height: 6px;
      margin-top: 6px;
      border-radius: 1px;
      background: var(--eq-ok);
    }
  }

  .eqsr-room__foot {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px 14px;
    margin-top: 9px;
    font-size: 11.5px;
    color: var(--eq-muted);
  }

  .eqsr-room__meta b {
    font-family: var(--eq-num);
    font-size: 13px;
    font-weight: 650;
    color: var(--eq-text);
    font-variant-numeric: tabular-nums;
  }

  .eqsr-room__go {
    margin-left: auto;
    padding: 4px 10px;
    border: 1px solid var(--eq-ink);
    border-radius: 3px;
    background: transparent;
    color: var(--eq-ink);
    font-size: 11.5px;
    font-weight: 650;
    cursor: pointer;
    transition: background-color 0.16s ease, color 0.16s ease, transform 0.14s var(--eq-ease-out);

    &:hover {
      background: var(--eq-ink);
      color: var(--eq-on-dark);
    }

    &:active {
      transform: scale(0.96);
    }

    &:focus-visible {
      outline: 2px solid var(--eq-teal);
      outline-offset: 2px;
    }
  }

  .eqsr-noroom {
    display: flex;
    align-items: flex-start;
    gap: 10px;
    margin: 14px 18px 16px;
    padding: 14px;
    border: 1px dashed var(--eq-line);
    border-radius: 5px;
    background: var(--eq-field);

    b {
      display: block;
      font-size: 13px;
      color: var(--eq-ink);
    }

    p {
      margin: 4px 0 0;
      font-size: 12px;
      line-height: 1.6;
      color: var(--eq-muted);
    }
  }

  .eqsr-noroom__mark {
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    width: 22px;
    height: 22px;
    border-radius: 3px;
    background: var(--eq-warn);
    color: #fff;
    font-family: var(--eq-mono);
    font-weight: 700;
    font-size: 12px;
  }

  /* ============================================================
     提示
     ============================================================ */
  .eqsr-tips__list {
    display: flex;
    flex-direction: column;
    margin: 0;
    padding: 6px 18px 12px;
    list-style: none;

    li {
      display: flex;
      align-items: flex-start;
      gap: 9px;
      min-width: 0;
      padding: 9px 0;
      border-top: 1px dashed var(--eq-line-soft);
      font-size: 12.5px;
      line-height: 1.65;
      color: var(--eq-text);
      animation: eq-rise-in 440ms var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 44ms + 120ms);
    }

    li:first-child {
      border-top: 0;
    }
  }

  .eqsr-tips__idx {
    flex: none;
    padding-top: 2px;
    font-family: var(--eq-mono);
    font-size: 10px;
    font-weight: 700;
    color: var(--eq-teal);
  }

  .eqsr-emptyline {
    margin: 0;
    padding: 18px;
    font-size: 12.5px;
    color: var(--eq-muted);
    text-align: center;
  }

  /* ============================================================
     响应式
     ============================================================ */
  @media (max-width: 1100px) {
    .eqsr-scenes {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  @media (max-width: 860px) {
    .eqsr-hero__inner {
      flex-direction: column;
      align-items: flex-start;
      gap: 10px;
    }

    .eqsr-hero__pills {
      justify-content: flex-start;
    }

    .eqsr-overview {
      flex-wrap: wrap;
      gap: 14px;
      padding: 16px;
    }

    .eqsr-ring {
      width: 108px;
      height: 108px;
    }

    .eqsr-ring__center b {
      font-size: 28px;
    }
  }

  @media (max-width: 680px) {
    .eqsr-hero {
      padding: 15px 14px;
    }

    .eqsr-hero__title {
      font-size: 20px;
    }

    .eqsr-composer {
      padding: 13px 12px 14px;
    }

    .eqsr-scenes {
      grid-template-columns: minmax(0, 1fr);
    }

    .eqsr-field {
      flex: 1 1 118px;
    }

    .eqsr-go {
      flex: 1 1 100%;
    }

    .eqsr-panel__head {
      padding: 12px 13px 11px;
    }

    .eqsr-overview {
      padding: 14px;
      gap: 12px;
    }

    .eqsr-ring {
      width: 96px;
      height: 96px;
    }

    .eqsr-ring__center b {
      font-size: 25px;
    }

    .eqsr-overview__main {
      flex: 1 1 190px;
    }

    .eqsr-equips,
    .eqsr-rooms {
      padding: 12px 12px 14px;
    }

    .eqsr-equip,
    .eqsr-room {
      padding: 11px 11px 10px;
    }

    .eqsr-equip__nums > div {
      padding: 6px 8px;
    }

    .eqsr-tips__list {
      padding: 4px 13px 10px;
    }

    .eqsr-noroom {
      margin: 12px;
    }

    .eqsr-room__go {
      margin-left: 0;
    }
  }

  /* 暗色主题适配 */
  html[data-theme='dark'] {
    .eqsr-go {
      border-color: var(--eq-lime);
      background: var(--eq-lime);
      color: #0e1512;

      &:hover:not(:disabled) {
        border-color: #d7f270;
        background: #d7f270;
      }

      i {
        color: #0e1512;
      }
    }

    .eqsr-go__spin {
      border-color: rgba(14, 21, 18, 0.25);
      border-top-color: #0e1512;
    }

    .eqsr-scene.is-on .eqsr-scene__icon {
      border-color: var(--eq-lime);
      background: var(--eq-lime);
      color: #0e1512;
    }

    .eqsr-equip__idx,
    .eqsr-room__rank {
      background: var(--eq-lime);
      color: #0e1512;
    }

    .eqsr-equip.is-ok {
      --state: #6fd0a6;
      --cov: #3fa87f;
    }

    .eqsr-equip.is-short {
      --state: #f0c07a;
      --cov: #c99236;
    }

    .eqsr-equip.is-empty,
    .eqsr-equip.is-maintenance {
      --state: #ff9a91;
      --cov: #d9645b;
    }

    .eqsr-state {
      background: #1b2823;
    }

    .eqsr-alt em {
      color: #6fd0a6;
    }

    .eqsr-fit.is-perfect {
      color: #7ad3ab;
      border-color: #24574e;
      background: #17332d;
    }

    .eqsr-fit.is-good {
      color: #8ed7ce;
      border-color: #24574e;
      background: #17332d;
    }

    .eqsr-fit.is-tight {
      color: #f0c07a;
      border-color: #5c4718;
      background: #33290f;
    }

    .eqsr-formerr,
    .eqsr-alert {
      background: #3a1c18;
      border-color: #6a3029;
      color: #f0b2aa;
    }

    .eqsr-alert__body p,
    .eqsr-alert button {
      color: #f0b2aa;
    }

    .eqsr-alert button {
      border-color: #8a4a42;
    }
  }
</style>