<template>
  <div class="eqp">
    <!-- 平台头部：仪器深绿仪表带 + 示波线 + 搜索 + 今日概览 -->
    <section class="eqp-hero">
      <!-- 扫描光带：沿仪表带自左向右匀速扫过，像频谱仪的一次扫频 -->
      <i class="eqp-hero__scan" aria-hidden="true"></i>
      <svg class="eqp-hero__scope" viewBox="0 0 420 170" preserveAspectRatio="none" aria-hidden="true">
        <line class="base" x1="0" y1="118" x2="420" y2="118" />
        <!-- 底迹：pathLength=1 后由 CSS 描线（dashoffset 1→0） -->
        <polyline
          id="eqp-scope-path"
          class="trace"
          pathLength="1"
          points="0,118 62,118 72,118 80,88 88,146 98,42 110,132 122,118 190,118 200,102 208,132 218,118 290,118 300,76 310,146 320,54 332,124 344,118 420,118"
        />
        <!-- 能量束：pathLength=100 的短划沿同一轨迹循环跑动 -->
        <polyline
          class="beam"
          pathLength="100"
          points="0,118 62,118 72,118 80,88 88,146 98,42 110,132 122,118 190,118 200,102 208,132 218,118 290,118 300,76 310,146 320,54 332,124 344,118 420,118"
        />
        <circle class="node" cx="98" cy="42" r="3" />
        <circle class="node node--b" cx="320" cy="54" r="3" />
        <!-- 探头光点：SMIL 沿示波轨迹巡航 -->
        <circle class="probe" r="3.4">
          <animateMotion dur="7.2s" repeatCount="indefinite" begin="1.1s" rotate="auto">
            <mpath href="#eqp-scope-path" />
          </animateMotion>
        </circle>
      </svg>
      <div class="eqp-hero__main">
        <span class="eqp-hero__eyebrow"><i></i>LABSHARE / 资源总览</span>
        <h1 class="eqp-hero__title">实验室资源，<mark>一处可见</mark></h1>
        <p class="eqp-hero__desc">设备 · 场地 · 耗材放进同一个资源池：借用、预约、领用、运维全流程在线办理</p>
        <div class="eqp-hero__search">
          <a-input-search
            v-model:value="keyword"
            placeholder="搜设备：示波器 / 交换机 / 树莓派 / 投影仪"
            enter-button="查找设备"
            size="large"
            allow-clear
            @search="goSearch"
          />
        </div>
      </div>

      <aside class="eqp-hero__side">
        <div class="eqp-hero__date">
          <span class="eqp-hero__year">{{ today.year }}</span>
          <span class="eqp-hero__day">{{ today.day }}</span>
          <span class="eqp-hero__week">{{ today.week }}</span>
        </div>
        <p class="eqp-hero__hello">{{ greeting }}，{{ realname }}</p>
        <div class="eqp-hero__todo">
          <span class="eqp-hero__todo-label">待处理</span>
          <b class="eqp-hero__todo-num"><EqCountUp :value="todoCount" :delay="420" :duration="820" /></b>
          <span class="eqp-hero__todo-label">项</span>
        </div>
      </aside>
    </section>

    <!-- 平台指标 -->
    <section class="eqp-kpis">
      <div v-for="(k, i) in kpis" :key="k.label" class="eqp-kpi" :style="{ '--i': i }">
        <div class="eqp-kpi__top">
          <span class="eqp-kpi__label">{{ k.label }}</span>
          <span class="eqp-kpi__idx">{{ String(i + 1).padStart(2, '0') }}</span>
        </div>
        <span class="eqp-kpi__value">
          <EqCountUp :value="k.value" :delay="160 + i * 64" /><i v-if="k.unit" class="eqp-kpi__unit">{{ k.unit }}</i>
        </span>
        <span class="eqp-kpi__hint">{{ k.hint }}</span>
      </div>
    </section>

    <!-- 服务入口：按权限展示 -->
    <section class="eqp-block">
      <header class="eqp-block__head">
        <div>
          <h2 class="eqp-block__title">服务入口</h2>
          <p class="eqp-block__sub">当前账号可见的业务入口，点击直接进入</p>
        </div>
        <span class="eqp-block__tag">{{ services.length }} 项可用</span>
      </header>
      <div class="eqp-services">
        <button v-for="(s, i) in services" :key="s.path" class="eqp-service" :style="{ '--i': i }" @click="go(s.path)">
          <span class="eqp-service__icon">
            <Icon :icon="s.icon" :size="20" />
          </span>
          <span class="eqp-service__body">
            <span class="eqp-service__name">{{ s.name }}</span>
            <span class="eqp-service__desc">{{ s.desc }}</span>
          </span>
          <span class="eqp-service__arrow">→</span>
        </button>
      </div>
    </section>

    <!-- 运营概览：借用趋势 + 活跃度 -->
    <section class="eqp-block">
      <header class="eqp-block__head">
        <div>
          <h2 class="eqp-block__title">运营概览</h2>
          <p class="eqp-block__sub">
            {{ updatedAt ? `数据截至 ${updatedAt}` : '正在同步数据' }} · 每 60 秒自动刷新
          </p>
        </div>
        <div class="eqp-ops">
          <span class="eqp-chip">
            <i :key="pingKey" class="eqp-chip__dot" :class="loadError ? 'is-bad' : 'is-ok'"></i>
            {{ loadError ? '同步失败' : '数据正常' }}
          </span>
          <span class="eqp-chip">在借 <b><EqCountUp :value="num(summary.onLoanCount)" :delay="620" :duration="700" /></b> 单</span>
          <span class="eqp-chip" :class="{ 'is-warn': todoCount > 0 }">
            待办 <b><EqCountUp :value="todoCount" :delay="680" :duration="700" /></b> 项
          </span>
          <span class="eqp-chip" :class="{ 'is-danger': num(summary.lowStockCount) > 0 }">
            低库存 <b><EqCountUp :value="num(summary.lowStockCount)" :delay="740" :duration="700" /></b> 项
          </span>
          <span class="eqp-seg">
            <button
              v-for="opt in rangeOptions"
              :key="opt"
              type="button"
              class="eqp-seg__btn"
              :class="{ 'is-active': range === opt }"
              @click="range = opt"
            >
              近 {{ opt }} 天
            </button>
          </span>
          <button type="button" class="eqp-refresh" :class="{ 'is-spin': loading }" title="刷新数据" @click="load">
            <svg viewBox="0 0 16 16" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round">
              <path d="M13.4 8a5.4 5.4 0 1 1-1.7-3.9" />
              <path d="M13.6 2.2v3.1h-3.1" />
            </svg>
          </button>
          <button
            type="button"
            class="eqp-screen"
            title="打开数据大屏 · 暗色沉浸视图"
            @click="go('/board-center/eqBoard')"
          >
            <svg viewBox="0 0 16 16" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <rect x="1.6" y="2.4" width="12.8" height="8.4" rx="1.6" />
              <path d="M5.6 13.6h4.8M8 10.8v2.8" />
            </svg>
            <span>数据大屏</span>
          </button>
        </div>
      </header>

      <div class="eqp-ops-grid">
        <!-- 借用申请趋势 -->
        <div class="eqp-panel">
          <header class="eqp-panel__head">
            <h3 class="eqp-panel__title">借用申请趋势</h3>
            <span class="eqp-panel__meta">近 {{ range }} 天 · 共 {{ trendTotal }} 单 · 峰值 {{ trendPeak }} 单</span>
          </header>
          <div class="eqp-chart">
            <div class="eqp-chart__yaxis">
              <span v-for="(tick, i) in axisTicks" :key="i">{{ tick }}</span>
            </div>
            <div class="eqp-chart__body">
              <div class="eqp-chart__lines">
                <i v-for="n in axisTicks.length" :key="n"></i>
              </div>
              <div :key="trendKey" class="eqp-chart__cols">
                <div
                  v-for="(d, i) in trendSeries"
                  :key="d.day"
                  :class="['eqp-chart__col', { 'is-peak': d.cnt > 0 && d.cnt === trendPeak }]"
                  :style="{ '--i': i }"
                  :title="`${d.label} · ${d.cnt} 单`"
                >
                  <span class="eqp-chart__track">
                    <span class="eqp-chart__plot">
                      <i :style="{ height: barHeight(d.cnt), '--i': i }"></i>
                      <em v-if="d.cnt" class="eqp-chart__val" :style="{ bottom: barHeight(d.cnt), '--i': i }">{{ d.cnt }}</em>
                    </span>
                  </span>
                  <span class="eqp-chart__x">{{ showDayLabel(i) ? d.day : '' }}</span>
                </div>
              </div>
            </div>
          </div>
          <p v-if="!loading && !trendTotal" class="eqp-empty">该时间段暂无借用申请</p>
        </div>

        <!-- 活跃度 -->
        <div class="eqp-panel">
          <header class="eqp-panel__head">
            <h3 class="eqp-panel__title">活跃度</h3>
            <span class="eqp-panel__meta">近 14 天</span>
          </header>
          <div class="eqp-heat">
            <div v-for="(row, ri) in heatRows" :key="row.key" class="eqp-heat__row">
              <span class="eqp-heat__label">{{ row.label }}</span>
              <div class="eqp-heat__cells">
                <span
                  v-for="(cell, ci) in row.cells"
                  :key="cell.day"
                  class="eqp-heat__cell"
                  :style="{ background: heatColor(cell.cnt), '--i': ri * 7 + ci }"
                  :title="`${cell.label} · ${cell.cnt} 单`"
                ></span>
              </div>
            </div>
          </div>
          <div class="eqp-heat__stats">
            <div class="eqp-heat__stat">
              <b><EqCountUp :value="heatStats.total" :delay="520" :duration="760" /></b><span>累计申请</span>
            </div>
            <div class="eqp-heat__stat">
              <b><EqCountUp :value="heatStats.avg" :decimals="1" :delay="580" :duration="760" /></b><span>日均</span>
            </div>
            <div class="eqp-heat__stat"><b>{{ heatStats.peakLabel }}</b><span>峰值日</span></div>
          </div>
          <div class="eqp-heat__foot">
            <span>颜色越深，当天申请越多</span>
            <span class="eqp-heat__scale">少 <i v-for="c in heatScale" :key="c" :style="{ background: c }"></i> 多</span>
          </div>
        </div>
      </div>
    </section>

    <!-- 资源与待办 -->
    <div class="eqp-main">
      <div class="eqp-col">
        <!-- 状态分布：借用申请 + 场地预约 -->
        <section class="eqp-card">
          <header class="eqp-card__head">
            <h3 class="eqp-card__title">状态分布</h3>
            <span class="eqp-card__meta">借用申请 {{ applyTotal }} 单 · 场地预约 {{ bookingTotal }} 单</span>
          </header>
          <div class="eqp-donuts">
            <div class="eqp-donut-block">
              <p class="eqp-donut-block__title">借用申请状态</p>
              <div v-if="applyDist.length" class="eqp-donut-wrap">
                <div class="eqp-donut">
                  <svg viewBox="0 0 140 140">
                    <circle class="eqp-donut__track" cx="70" cy="70" r="52" fill="none" stroke-width="15" />
                    <circle
                      v-for="(seg, si) in applySegs"
                      :key="seg.key"
                      class="eqp-donut__seg"
                      cx="70"
                      cy="70"
                      r="52"
                      fill="none"
                      :stroke="seg.color"
                      stroke-width="15"
                      :stroke-dasharray="seg.dash"
                      :stroke-dashoffset="seg.offset"
                      :style="{ '--i': si }"
                    />
                    <!-- 外圈雷达扫描弧：细线绕环旋转，给静态环形图一点「在跑数」的感觉 -->
                    <circle class="eqp-donut__sweep" cx="70" cy="70" r="62" fill="none" stroke-width="1.5" stroke-linecap="round" />
                  </svg>
                  <div class="eqp-donut__center">
                    <b><EqCountUp :value="applyTotal" :delay="380" :duration="800" /></b>
                    <span>申请单</span>
                  </div>
                </div>
                <ul class="eqp-dist">
                  <li v-for="item in applyDist" :key="item.key" class="eqp-dist__item">
                    <i class="eqp-dist__dot" :style="{ background: item.color }"></i>
                    <span class="eqp-dist__label">{{ item.label }}</span>
                    <span class="eqp-dist__value">{{ item.count }}</span>
                    <span class="eqp-dist__pct">{{ item.pct }}%</span>
                  </li>
                </ul>
              </div>
              <p v-else class="eqp-empty">暂无申请数据</p>
            </div>

            <div class="eqp-donut-block">
              <p class="eqp-donut-block__title">场地预约状态</p>
              <div v-if="bookingDist.length" class="eqp-donut-wrap">
                <div class="eqp-donut">
                  <svg viewBox="0 0 140 140">
                    <circle class="eqp-donut__track" cx="70" cy="70" r="52" fill="none" stroke-width="15" />
                    <circle
                      v-for="(seg, si) in bookingSegs"
                      :key="seg.key"
                      class="eqp-donut__seg"
                      cx="70"
                      cy="70"
                      r="52"
                      fill="none"
                      :stroke="seg.color"
                      stroke-width="15"
                      :stroke-dasharray="seg.dash"
                      :stroke-dashoffset="seg.offset"
                      :style="{ '--i': si }"
                    />
                    <circle class="eqp-donut__sweep" cx="70" cy="70" r="62" fill="none" stroke-width="1.5" stroke-linecap="round" />
                  </svg>
                  <div class="eqp-donut__center">
                    <b><EqCountUp :value="bookingTotal" :delay="440" :duration="800" /></b>
                    <span>预约单</span>
                  </div>
                </div>
                <ul class="eqp-dist">
                  <li v-for="item in bookingDist" :key="item.key" class="eqp-dist__item">
                    <i class="eqp-dist__dot" :style="{ background: item.color }"></i>
                    <span class="eqp-dist__label">{{ item.label }}</span>
                    <span class="eqp-dist__value">{{ item.count }}</span>
                    <span class="eqp-dist__pct">{{ item.pct }}%</span>
                  </li>
                </ul>
              </div>
              <p v-else class="eqp-empty">暂无预约数据</p>
            </div>
          </div>
        </section>

        <!-- 四张排行面板 -->
        <div class="eqp-ranks">
          <section class="eqp-card">
            <header class="eqp-card__head">
              <h3 class="eqp-card__title">场地预约热度</h3>
              <span class="eqp-card__meta">近 30 天 TOP5</span>
            </header>
            <div v-for="(r, i) in roomTop" :key="r.name" class="eqp-rank" :style="{ '--i': i }">
              <span :class="['eqp-rank__no', i < 3 ? 'eqp-rank__no--top' : '']">{{ i + 1 }}</span>
              <span class="eqp-rank__name" :title="r.name">{{ r.name }}</span>
              <span class="eqp-rank__bar"><i :style="{ width: pct(r.cnt, maxRoom), '--i': i }"></i></span>
              <span class="eqp-rank__val">{{ r.cnt }} 次</span>
            </div>
            <p v-if="!roomTop.length" class="eqp-empty">暂无预约数据，去「场地预约」下第一单</p>
          </section>

          <section class="eqp-card">
            <header class="eqp-card__head">
              <h3 class="eqp-card__title">设备状态分布</h3>
              <span class="eqp-card__meta">共 {{ equipmentCount }} 类 / {{ equipmentTotal }} 台</span>
            </header>
            <div v-for="(e, i) in equipmentStatus" :key="e.status" class="eqp-status" :style="{ '--i': i }">
              <span class="eqp-status__dot" :style="{ background: statusColor(e.status) }"></span>
              <span class="eqp-status__label">{{ statusText(e.status) }}</span>
              <span class="eqp-status__bar">
                <i :style="{ width: pct(e.cnt, maxStatus), background: statusColor(e.status), '--i': i }"></i>
              </span>
              <span class="eqp-status__val">{{ e.cnt }} 类 · {{ e.total }} 台</span>
            </div>
            <p v-if="!equipmentStatus.length" class="eqp-empty">暂无设备数据</p>
          </section>

          <section class="eqp-card">
            <header class="eqp-card__head">
              <h3 class="eqp-card__title">耗材领用 TOP5</h3>
              <span class="eqp-card__meta">按领用数量</span>
            </header>
            <div v-for="(c, i) in consumableTop" :key="c.name" class="eqp-rank" :style="{ '--i': i }">
              <span :class="['eqp-rank__no', i < 3 ? 'eqp-rank__no--top' : '']">{{ i + 1 }}</span>
              <span class="eqp-rank__name" :title="c.name">{{ c.name }}</span>
              <span class="eqp-rank__bar"><i :style="{ width: pct(c.total, maxConsumable), '--i': i }"></i></span>
              <span class="eqp-rank__val">{{ c.total }} 件</span>
            </div>
            <p v-if="!consumableTop.length" class="eqp-empty">暂无领用数据</p>
          </section>

          <section class="eqp-card">
            <header class="eqp-card__head">
              <h3 class="eqp-card__title">近 6 个月维修成本</h3>
              <span class="eqp-card__meta">合计 ¥{{ repairTotal }}</span>
            </header>
            <div v-for="(r, i) in repairCost" :key="r.month" class="eqp-rank eqp-rank--plain" :style="{ '--i': i }">
              <span class="eqp-rank__name">{{ r.month }}</span>
              <span class="eqp-rank__bar"><i :style="{ width: pct(r.cost, maxRepair), '--i': i }"></i></span>
              <span class="eqp-rank__val">¥{{ money(r.cost) }}</span>
            </div>
            <p v-if="!repairCost.length" class="eqp-empty">暂无维修记录</p>
          </section>
        </div>
      </div>

      <aside class="eqp-col eqp-col--side">
        <section class="eqp-card">
          <header class="eqp-card__head">
            <h3 class="eqp-card__title">我的待办</h3>
            <span class="eqp-card__meta">按角色汇总</span>
          </header>
          <button v-for="(t, i) in todos" :key="t.label" class="eqp-todo" :style="{ '--i': i }" @click="go(t.path)">
            <span class="eqp-todo__num" :class="{ 'eqp-todo__num--warn': t.count > 0 }">
              <EqCountUp :value="t.count" :delay="520 + i * 50" :duration="700" />
            </span>
            <span class="eqp-todo__label">{{ t.label }}</span>
            <span class="eqp-todo__go">处理</span>
          </button>
        </section>

        <section class="eqp-card">
          <header class="eqp-card__head">
            <h3 class="eqp-card__title">最新通知</h3>
            <a class="eqp-card__link" @click="go('/service-center/eqNoticeList')">全部</a>
          </header>
          <div v-if="notices.length" class="eqp-notices">
            <a
              v-for="(n, i) in notices"
              :key="n.id"
              class="eqp-notice"
              :style="{ '--i': i }"
              @click="go('/service-center/eqNoticeList')"
            >
              <span class="eqp-notice__dot" :class="{ 'eqp-notice__dot--unread': n.isRead !== '1' }"></span>
              <span class="eqp-notice__body">
                <span class="eqp-notice__title">{{ n.title }}</span>
                <span class="eqp-notice__time">{{ shortTime(n.createTime) }}</span>
              </span>
            </a>
          </div>
          <p v-else class="eqp-empty">暂无通知</p>
        </section>

        <section class="eqp-ai" @click="go('/eqai/assistant')">
          <div class="eqp-ai__head">
            <span class="eqp-ai__logo">AI</span>
            <span class="eqp-ai__title">实验室智能助手</span>
          </div>
          <p class="eqp-ai__desc">问库存、找空场地、查规则，一句话给答案</p>
          <span class="eqp-ai__link">去提问 →<i class="eqp-ai__caret" aria-hidden="true"></i></span>
        </section>
      </aside>
    </div>
  </div>
</template>

<script lang="ts" name="eqportal-home" setup>
  import { ref, computed, onMounted, onUnmounted, watch } from 'vue';
  import { useRouter } from 'vue-router';
  import { Icon } from '/@/components/Icon';
  import { useUserStore } from '/@/store/modules/user';
  import { usePermissionStore } from '/@/store/modules/permission';
  import EqCountUp from '/@/views/equipment/components/EqCountUp.vue';
  import { getPortalOverview, getLatestNotices } from './EqPortal.api';
  import { APPLY_STATUS } from '/@/views/equipment/applyStatus';
  import { BOOKING_STATUS } from '/@/views/eqbooking/EqBooking.data';

  const router = useRouter();
  const userStore = useUserStore();
  const permissionStore = usePermissionStore();

  /** 状态配色沿用主题令牌（低饱和状态色），不用看板的深色板 */
  const APPLY_COLOR: Record<string, string> = {
    '0': '#A7650B', // 待审批
    '1': '#177A55', // 已通过
    '2': '#C1352B', // 已驳回
    '3': '#1C64C8', // 已借出
    '4': '#7A8781', // 已归还
    '5': '#7E1F1B', // 已超期（与已驳回拉开）
    '6': '#65549A', // 待二级审批
    '7': '#B4BEB8', // 已取消
  };
  const BOOKING_COLOR: Record<string, string> = {
    '0': '#A7650B', // 待审核
    '1': '#177A55', // 已通过
    '2': '#C1352B', // 已驳回
    '3': '#1C64C8', // 使用中
    '4': '#7A8781', // 已完成
    '5': '#B4BEB8', // 已取消
    '6': '#7E1F1B', // 已爽约
  };
  /** 活跃度色阶：冷调台面上由浅到深的青绿 */
  const HEAT_SCALE = ['#DCE4DE', '#BFD8D0', '#85B8AC', '#3E867C', '#0E5A54'];

  const keyword = ref('');
  const summary = ref<Record<string, any>>({});
  const equipmentStatus = ref<any[]>([]);
  const roomTop = ref<any[]>([]);
  const applyTrendRaw = ref<any[]>([]);
  const applyStatusRaw = ref<any[]>([]);
  const bookingStatusRaw = ref<any[]>([]);
  const consumableTop = ref<any[]>([]);
  const repairCost = ref<any[]>([]);
  const notices = ref<any[]>([]);
  const loading = ref(true);
  const loadError = ref(false);
  const updatedAt = ref('');

  const rangeOptions = [7, 14];
  const range = ref(14);
  let timer: any = null;
  /** 趋势柱图重挂载的钥匙：首次拿到数据 / 切换时间范围时 +1 → 柱子重新从底部生长 */
  const trendKey = ref(0);
  /** 在线状态点重挂载的钥匙：每次同步成功 +1 → 声呐环脉冲一次 */
  const pingKey = ref(0);
  let firstLoaded = false;

  watch(range, () => {
    trendKey.value += 1;
  });

  const realname = computed(() => userStore.getUserInfo?.realname || userStore.getUserInfo?.username || '同学');

  const today = computed(() => {
    const d = new Date();
    const day = `${d.getMonth() + 1} 月 ${d.getDate()} 日`;
    const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    return { day, week, year: String(d.getFullYear()) };
  });

  const greeting = computed(() => {
    const h = new Date().getHours();
    if (h < 6) return '夜深了';
    if (h < 11) return '早上好';
    if (h < 14) return '中午好';
    if (h < 18) return '下午好';
    return '晚上好';
  });

  const todoCount = computed(() => {
    const s = summary.value;
    return (
      num(s.pendingBookingCount) + num(s.pendingTransferCount) + num(s.pendingDisposalCount) + num(s.lowStockCount)
    );
  });

  const kpis = computed(() => [
    { label: '在册设备', value: num(summary.value.equipmentTotal), unit: '台', hint: `${num(summary.value.equipmentCount)} 种品类` },
    { label: '当前可借', value: num(summary.value.equipmentAvailable), unit: '台', hint: '实时库存口径' },
    { label: '开放场地', value: num(summary.value.roomCount), unit: '个', hint: '实验室 / 机房 / 会议室' },
    { label: '耗材品类', value: num(summary.value.consumableCount), unit: '类', hint: `低于预警 ${num(summary.value.lowStockCount)} 项` },
    { label: '在借设备', value: num(summary.value.onLoanNum ?? summary.value.onLoanCount), unit: '台', hint: `累计申请 ${num(summary.value.applyCount)} 单` },
    { label: '今日预约', value: num(summary.value.todayBookingCount), unit: '单', hint: `待审核 ${num(summary.value.pendingBookingCount)} 单` },
  ]);

  const equipmentCount = computed(() => num(summary.value.equipmentCount));
  const equipmentTotal = computed(() => num(summary.value.equipmentTotal));

  const todos = computed(() => [
    { label: '场地预约待审核', count: num(summary.value.pendingBookingCount), path: '/equipment-center/eqRoomBooking' },
    { label: '资产调拨待审批', count: num(summary.value.pendingTransferCount), path: '/service-center/eqTransferList' },
    { label: '报废单待鉴定', count: num(summary.value.pendingDisposalCount), path: '/service-center/eqDisposalList' },
    { label: '耗材低于预警线', count: num(summary.value.lowStockCount), path: '/equipment-center/eqConsumableList' },
  ]);

  /** 服务入口：图标与配色统一走台面令牌，不再带已废弃的内联色值 */
  const SERVICES = [
    { name: '智配方案', desc: '说需求自动配设备与场地', path: '/equipment-center/eqSmart', icon: 'ant-design:appstore-outlined' },
    { name: '资源智图', desc: '一屏看清空间态势与设备', path: '/equipment-center/eqAtlas', icon: 'ant-design:bar-chart-outlined' },
    { name: '设备大厅', desc: '浏览与申请借用', path: '/equipment-center/eqEquipmentHall', icon: 'ant-design:appstore-outlined' },
    { name: '场地预约', desc: '按时段预约实验室', path: '/equipment-center/eqRoomBooking', icon: 'ant-design:calendar-outlined' },
    { name: '耗材领用', desc: '申领并跟踪发放', path: '/borrow-center/eqConsumeRecordList', icon: 'ant-design:inbox-outlined' },
    { name: '借用申请', desc: '查看审批进度', path: '/borrow-center/eqApplyList', icon: 'ant-design:file-text-outlined' },
    { name: '维修报修', desc: '故障上报与验收', path: '/service-center/eqRepairList', icon: 'ant-design:tool-outlined' },
    { name: '资产调拨', desc: '跨场地位置变更', path: '/service-center/eqTransferList', icon: 'ant-design:swap-outlined' },
    { name: '统计报表', desc: '利用率与费用导出', path: '/board-center/eqReport', icon: 'ant-design:bar-chart-outlined' },
    { name: '智能助手', desc: '一句话查库存规则', path: '/eqai/assistant', icon: 'ant-design:message-outlined' },
  ];

  const accessiblePaths = computed(() => {
    const paths = new Set<string>();
    const walk = (menus: any[]) => {
      (menus || []).forEach((m) => {
        if (m.path) paths.add(m.path);
        if (m.children?.length) walk(m.children);
      });
    };
    walk(permissionStore.getBackMenuList);
    return paths;
  });

  const services = computed(() => SERVICES.filter((s) => accessiblePaths.value.has(s.path)));

  const maxRoom = computed(() => Math.max(...roomTop.value.map((i) => num(i.cnt)), 1));
  const maxStatus = computed(() => Math.max(...equipmentStatus.value.map((i) => num(i.cnt)), 1));
  const maxConsumable = computed(() => Math.max(...consumableTop.value.map((i) => num(i.total)), 1));
  const maxRepair = computed(() => Math.max(...repairCost.value.map((i) => num(i.cost)), 1));
  const repairTotal = computed(() => repairCost.value.reduce((sum, item) => sum + num(item.cost), 0));

  function num(v: any) {
    const n = Number(v);
    return Number.isFinite(n) ? n : 0;
  }
  function money(v: any) {
    return num(v).toLocaleString('zh-CN', { maximumFractionDigits: 2 });
  }
  function pct(v: any, max: number) {
    const n = num(v);
    return `${Math.max(Math.round((n / (max || 1)) * 100), n > 0 ? 4 : 0)}%`;
  }
  function statusText(s: string) {
    return { '1': '正常可用', '2': '维修中', '3': '停用', '4': '已报废' }[s] || '其他';
  }
  function statusColor(s: string) {
    return { '1': '#177A55', '2': '#A7650B', '3': '#7A8781', '4': '#C1352B' }[s] || '#14655F';
  }
  function shortTime(t: string) {
    if (!t) return '';
    return String(t).slice(5, 16);
  }

  // ---------- 借用趋势（补齐无数据日期，避免 x 轴错位） ----------
  const trendMap = computed(() => {
    const map = new Map<string, number>();
    applyTrendRaw.value.forEach((item) => map.set(String(item.day), num(item.cnt)));
    return map;
  });

  const seriesAll = computed(() => {
    const cells: any[] = [];
    const now = new Date();
    for (let i = 13; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i);
      const key = `${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
      cells.push({
        day: key,
        label: `${d.getMonth() + 1}/${d.getDate()}`,
        cnt: trendMap.value.get(key) || 0,
      });
    }
    return cells;
  });

  const trendSeries = computed(() => seriesAll.value.slice(14 - range.value));
  const trendTotal = computed(() => trendSeries.value.reduce((sum, d) => sum + d.cnt, 0));
  const trendPeak = computed(() => Math.max(...trendSeries.value.map((d) => d.cnt), 0));

  function niceStep(raw: number): number {
    const exp = Math.floor(Math.log10(Math.max(raw, 1)));
    const base = Math.pow(10, exp);
    const n = raw / base;
    const step = n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10;
    return Math.max(step * base, 1);
  }

  const axisStep = computed(() => niceStep(Math.max(trendPeak.value, 1) / 4));
  const axisTicks = computed(() => {
    const step = axisStep.value;
    const top = Math.max(Math.ceil(Math.max(trendPeak.value, 1) / step) * step, step * 4);
    const ticks: number[] = [];
    for (let v = top; v >= 0; v -= step) ticks.push(v);
    return ticks;
  });
  const axisMax = computed(() => axisTicks.value[0] || 4);
  function barHeight(cnt: number): string {
    if (!cnt) return '0%';
    return `${Math.max((cnt / axisMax.value) * 100, 3)}%`;
  }
  function showDayLabel(index: number): boolean {
    if (trendSeries.value.length <= 7) return true;
    return index % 2 === 0 || index === trendSeries.value.length - 1;
  }

  // ---------- 活跃度 ----------
  const heatRows = computed(() => {
    const rows: any[] = [];
    for (let i = 0; i < seriesAll.value.length; i += 7) {
      const chunk = seriesAll.value.slice(i, i + 7);
      rows.push({
        key: chunk[0].day,
        label: `${chunk[0].day} – ${chunk[chunk.length - 1].day}`,
        cells: chunk,
      });
    }
    return rows;
  });
  const heatMax = computed(() => Math.max(...seriesAll.value.map((d) => d.cnt), 1));
  function heatColor(cnt: number): string {
    if (!cnt) return HEAT_SCALE[0];
    const ratio = cnt / heatMax.value;
    if (ratio <= 0.25) return HEAT_SCALE[1];
    if (ratio <= 0.5) return HEAT_SCALE[2];
    if (ratio <= 0.8) return HEAT_SCALE[3];
    return HEAT_SCALE[4];
  }
  const heatStats = computed(() => {
    const cells = seriesAll.value;
    const total = cells.reduce((sum, d) => sum + d.cnt, 0);
    const peak = cells.reduce((best, d) => (d.cnt > best.cnt ? d : best), { cnt: 0, day: '—' });
    return {
      total,
      avg: (total / (cells.length || 1)).toFixed(1),
      peakLabel: peak.cnt ? peak.day : '—',
    };
  });
  const heatScale = HEAT_SCALE;

  // ---------- 状态分布 ----------
  function buildDist(list: any[], labelOf: (status: string) => string, colorOf: (status: string) => string) {
    const total = list.reduce((sum, item) => sum + num(item.cnt), 0);
    const rows = list
      .map((item) => {
        const status = String(item.status);
        return { key: status, label: labelOf(status), color: colorOf(status), count: num(item.cnt) };
      })
      .filter((item) => item.count > 0)
      .sort((a, b) => b.count - a.count)
      .map((item) => ({ ...item, pct: total ? ((item.count / total) * 100).toFixed(1) : '0.0' }));
    return { rows, total };
  }

  const applyDistData = computed(() =>
    buildDist(
      applyStatusRaw.value,
      (status) => APPLY_STATUS[status]?.label || status,
      (status) => APPLY_COLOR[status] || '#8A9199'
    )
  );
  const applyDist = computed(() => applyDistData.value.rows);
  const applyTotal = computed(() => applyDistData.value.total);

  const bookingDistData = computed(() =>
    buildDist(
      bookingStatusRaw.value,
      (status) => BOOKING_STATUS[status] || status,
      (status) => BOOKING_COLOR[status] || '#8A9199'
    )
  );
  const bookingDist = computed(() => bookingDistData.value.rows);
  const bookingTotal = computed(() => bookingDistData.value.total);

  function buildSegs(rows: any[], total: number) {
    const circumference = 2 * Math.PI * 52;
    let acc = 0;
    return rows.map((row) => {
      const raw = total ? (row.count / total) * circumference : 0;
      const len = Math.max(raw - (raw > 8 ? 3 : 0), 0);
      const seg = { ...row, dash: `${len} ${circumference - len}`, offset: -acc };
      acc += raw;
      return seg;
    });
  }
  const applySegs = computed(() => buildSegs(applyDist.value, applyTotal.value));
  const bookingSegs = computed(() => buildSegs(bookingDist.value, bookingTotal.value));

  function go(path: string) {
    router.push(path);
  }

  function goSearch(kw: string) {
    const q = (kw || '').trim();
    if (!q) return;
    router.push({ path: '/equipment-center/eqEquipmentHall', query: { keyword: q } });
  }

  async function load() {
    loading.value = true;
    loadError.value = false;
    const results = await Promise.allSettled([
      getPortalOverview(),
      getLatestNotices({ pageNo: 1, pageSize: 5, column: 'createTime', order: 'desc' }),
    ]);
    if (results[0].status === 'fulfilled') {
      const data: any = results[0].value || {};
      summary.value = data.summary || {};
      equipmentStatus.value = data.equipmentStatus || [];
      roomTop.value = data.roomTop || [];
      applyTrendRaw.value = data.applyTrend || [];
      applyStatusRaw.value = data.applyStatus || [];
      bookingStatusRaw.value = data.bookingStatus || [];
      consumableTop.value = data.consumableTop || [];
      repairCost.value = data.repairCost || [];
      updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false });
      if (!firstLoaded) {
        firstLoaded = true;
        trendKey.value += 1;
      }
      pingKey.value += 1;
    } else {
      loadError.value = true;
    }
    if (results[1].status === 'fulfilled') {
      const data: any = results[1].value || {};
      notices.value = data.records || [];
    }
    loading.value = false;
  }

  onMounted(() => {
    load();
    timer = setInterval(load, 60000);
  });
  onUnmounted(() => timer && clearInterval(timer));
</script>

<style lang="less" scoped>
  .eqp {
    max-width: 1440px;
    margin: 0 auto;
    padding-bottom: 8px;
    color: var(--eq-text);
  }

  /* ---------- Hero：仪器深绿仪表带 ---------- */
  .eqp-hero {
    position: relative;
    display: flex;
    gap: 28px;
    align-items: stretch;
    padding: 28px 32px 26px;
    border: 1px solid rgba(233, 239, 233, 0.14);
    border-radius: 6px;
    color: var(--eq-on-dark);
    background-color: var(--eq-petrol);
    background-image: linear-gradient(rgba(233, 239, 233, 0.05) 1px, transparent 1px),
      linear-gradient(90deg, rgba(233, 239, 233, 0.05) 1px, transparent 1px);
    background-size: 28px 28px;
    overflow: hidden;
  }
  .eqp-hero__scope {
    position: absolute;
    right: 214px;
    bottom: 0;
    z-index: 0;
    width: 330px;
    height: 150px;
    opacity: 0.5;
    pointer-events: none;

    .base {
      stroke: rgba(233, 239, 233, 0.14);
      stroke-width: 1;
      stroke-dasharray: 3 6;
      vector-effect: non-scaling-stroke;
    }
    polyline {
      fill: none;
      stroke: var(--eq-lime);
      stroke-width: 2;
      stroke-linejoin: round;
      stroke-linecap: round;
      vector-effect: non-scaling-stroke;
    }
    circle {
      fill: var(--eq-lime);
    }
  }
  .eqp-hero__main {
    position: relative;
    z-index: 1;
    flex: 1;
    min-width: 0;
  }
  .eqp-hero__eyebrow {
    display: inline-flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 14px;
    font-family: var(--eq-mono);
    font-size: 11px;
    letter-spacing: 0.16em;
    color: rgba(233, 239, 233, 0.62);

    i {
      flex: none;
      width: 7px;
      height: 7px;
      background: var(--eq-lime);
    }
  }
  .eqp-hero__title {
    margin: 0;
    font-family: var(--eq-sans);
    font-size: clamp(28px, 2.7vw, 38px);
    line-height: 1.22;
    font-weight: 800;
    letter-spacing: -0.02em;
    color: var(--eq-on-dark);

    mark {
      display: inline-block;
      margin-left: 2px;
      padding: 0 9px 3px;
      background: var(--eq-lime);
      color: var(--eq-ink);
      line-height: 1.18;
    }
  }
  .eqp-hero__desc {
    margin: 12px 0 19px;
    font-size: 13.5px;
    line-height: 1.7;
    color: rgba(233, 239, 233, 0.66);
  }
  .eqp-hero__search {
    max-width: 500px;

    :deep(.ant-input-group-wrapper) {
      width: 100%;
    }
    :deep(.ant-input-affix-wrapper) {
      height: 44px;
      padding: 0 13px;
      border: 1px solid transparent;
      border-right: 0;
      border-radius: 4px 0 0 4px;
      background: #f3f6f3;
      box-shadow: none;
    }
    :deep(.ant-input-affix-wrapper:hover),
    :deep(.ant-input-affix-wrapper:focus-within) {
      border-color: var(--eq-lime) !important;
      box-shadow: none !important;
    }
    :deep(.ant-input) {
      background: transparent;
      color: var(--eq-ink);
      font-size: 13.5px;
    }
    :deep(.ant-input::placeholder) {
      color: #63716b;
    }
    :deep(.ant-input-prefix) {
      color: #63716b;
    }
    :deep(.ant-input-search-button) {
      height: 44px !important;
      padding: 0 20px !important;
      border: 0 !important;
      border-radius: 0 4px 4px 0 !important;
      background: var(--eq-lime) !important;
      color: var(--eq-ink) !important;
      font-weight: 750;
      letter-spacing: 0.04em;
      box-shadow: none !important;

      &:hover {
        background: #bde04c !important;
      }
    }
  }

  .eqp-hero__side {
    position: relative;
    z-index: 1;
    width: 222px;
    flex: none;
    display: flex;
    flex-direction: column;
    gap: 9px;
    padding-left: 24px;
    border-left: 1px solid rgba(233, 239, 233, 0.16);
  }
  .eqp-hero__date {
    display: flex;
    align-items: baseline;
    flex-wrap: wrap;
    gap: 4px 9px;
  }
  .eqp-hero__year {
    width: 100%;
    font-family: var(--eq-mono);
    font-size: 10.5px;
    letter-spacing: 0.16em;
    color: rgba(233, 239, 233, 0.5);
  }
  .eqp-hero__day {
    font-size: 22px;
    font-weight: 750;
    letter-spacing: -0.02em;
    color: var(--eq-on-dark);
  }
  .eqp-hero__week {
    font-size: 12px;
    color: rgba(233, 239, 233, 0.56);
  }
  .eqp-hero__hello {
    margin: 2px 0 0;
    font-size: 13px;
    color: rgba(233, 239, 233, 0.72);
  }
  .eqp-hero__todo {
    display: flex;
    align-items: baseline;
    gap: 6px;
    margin-top: auto;
    padding-top: 8px;
  }
  .eqp-hero__todo-label {
    font-size: 12px;
    color: rgba(233, 239, 233, 0.56);
  }
  .eqp-hero__todo-num {
    font-family: var(--eq-num);
    font-size: 30px;
    font-weight: 400;
    line-height: 1;
    color: var(--eq-lime);
    font-variant-numeric: tabular-nums;
  }

  /* ---------- KPI：一条连续读数带，而不是 6 张白卡 ---------- */
  .eqp-kpis {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    gap: 0;
    margin: 14px 0 16px;
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    background: var(--eq-surface);
    overflow: hidden;
  }
  .eqp-kpi {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 14px 17px 14px;
    border-left: 1px solid var(--eq-line-soft);
    background: transparent;
    transition: background-color 0.16s ease;
  }
  .eqp-kpi:first-child {
    border-left: 0;
  }
  .eqp-kpi:hover {
    background: var(--eq-field);
  }
  .eqp-kpi__top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }
  .eqp-kpi__label {
    font-size: 12px;
    color: var(--eq-secondary);
  }
  .eqp-kpi__idx {
    font-family: var(--eq-mono);
    font-size: 9.5px;
    letter-spacing: 0.08em;
    color: #8A9790;
  }
  .eqp-kpi__value {
    font-family: var(--eq-num);
    font-size: 28px;
    font-weight: 400;
    line-height: 1.05;
    letter-spacing: -0.01em;
    color: var(--eq-ink);
    font-variant-numeric: tabular-nums;
  }
  .eqp-kpi__unit {
    margin-left: 4px;
    font-family: var(--eq-sans);
    font-size: 11px;
    font-weight: 500;
    font-style: normal;
    color: var(--eq-muted);
  }
  .eqp-kpi__hint {
    font-size: 11.5px;
    color: var(--eq-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  /* ---------- 区块：与台面近色的面板 ---------- */
  .eqp-block {
    background: var(--eq-surface);
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    padding: 19px 22px 21px;
    margin-bottom: 14px;
  }
  .eqp-block__head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 15px;
  }
  .eqp-block__title {
    display: flex;
    align-items: center;
    gap: 11px;
    margin: 0;
    font-size: 16px;
    font-weight: 750;
    letter-spacing: -0.2px;
    color: var(--eq-ink);

    &::before {
      content: '';
      flex: none;
      width: 8px;
      height: 8px;
      margin-right: 4px;
      background: var(--eq-ink);
      box-shadow: 3px 3px 0 var(--eq-lime);
    }
  }
  .eqp-block__sub {
    margin: 6px 0 0 22px;
    font-size: 12px;
    color: var(--eq-muted);
  }
  .eqp-block__tag {
    font-family: var(--eq-mono);
    font-size: 10px;
    letter-spacing: 0.06em;
    color: var(--eq-secondary);
    background: var(--eq-field);
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    padding: 4px 9px;
    white-space: nowrap;
  }

  /* 服务入口：用发丝线分隔的平铺索引，不再给每项套盒子 */
  .eqp-services {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 0;
    border: 1px solid var(--eq-line-soft);
    border-radius: 4px;
    overflow: hidden;
  }
  .eqp-service {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 13px 14px;
    text-align: left;
    background: transparent;
    border: 0;
    border-left: 1px solid var(--eq-line-soft);
    border-top: 1px solid var(--eq-line-soft);
    border-radius: 0;
    cursor: pointer;
    transition: background-color 0.16s ease;
  }
  .eqp-service:nth-child(4n + 1) {
    border-left: 0;
  }
  .eqp-service:nth-child(-n + 4) {
    border-top: 0;
  }
  .eqp-service:hover {
    background: var(--eq-field);
  }
  .eqp-service:focus-visible {
    outline: 2px solid var(--eq-teal);
    outline-offset: -2px;
  }
  .eqp-service__icon {
    flex: none;
    width: 34px;
    height: 34px;
    border-radius: 4px;
    border: 1px solid var(--eq-line);
    background: var(--eq-field);
    color: var(--eq-teal);
    display: flex;
    align-items: center;
    justify-content: center;
    transition: background-color 0.16s ease, color 0.16s ease, border-color 0.16s ease;
  }
  .eqp-service:hover .eqp-service__icon {
    background: var(--eq-ink);
    border-color: var(--eq-ink);
    color: var(--eq-lime);
  }
  .eqp-service__body {
    display: flex;
    flex-direction: column;
    gap: 3px;
    min-width: 0;
    flex: 1;
  }
  .eqp-service__name {
    font-size: 13px;
    font-weight: 650;
    color: var(--eq-ink);
  }
  .eqp-service__desc {
    font-size: 11.5px;
    color: var(--eq-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqp-service__arrow {
    flex: none;
    font-size: 13px;
    color: #96A39C;
    transition: transform 0.16s ease, color 0.16s ease;
  }
  .eqp-service:hover .eqp-service__arrow {
    color: var(--eq-teal);
    transform: translateX(2px);
  }

  /* ---------- 运营概览：工具条 ---------- */
  .eqp-ops {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    gap: 6px;
  }
  .eqp-chip {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    height: 25px;
    padding: 0 9px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    font-size: 11.5px;
    color: var(--eq-secondary);
    white-space: nowrap;

    b {
      font-family: var(--eq-num);
      font-weight: 500;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;
    }
    &.is-warn {
      border-color: #D8C092;
      background: #F3ECDC;
      b {
        color: var(--eq-warn);
      }
    }
    &.is-danger {
      border-color: #DDB4AE;
      background: #F4E3E0;
      b {
        color: var(--eq-danger);
      }
    }
  }
  .eqp-chip__dot {
    width: 6px;
    height: 6px;
    border-radius: 1px;
    &.is-ok {
      background: var(--eq-ok);
    }
    &.is-bad {
      background: var(--eq-danger);
    }
  }
  .eqp-seg {
    display: inline-flex;
    padding: 2px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-surface-2);
  }
  .eqp-seg__btn {
    height: 21px;
    padding: 0 9px;
    border: 0;
    border-radius: 2px;
    background: transparent;
    font-size: 11px;
    color: var(--eq-muted);
    cursor: pointer;
    transition: color 0.16s ease, background-color 0.16s ease;

    &:hover {
      color: var(--eq-ink);
    }
    &.is-active {
      background: var(--eq-ink);
      color: var(--eq-lime);
      font-weight: 700;
    }
  }
  .eqp-refresh {
    display: grid;
    place-items: center;
    width: 25px;
    height: 25px;
    border: 1px solid var(--eq-line);
    border-radius: 3px;
    background: var(--eq-field);
    color: var(--eq-secondary);
    cursor: pointer;
    transition: border-color 0.16s ease, color 0.16s ease;

    &:hover {
      border-color: var(--eq-ink);
      color: var(--eq-teal);
    }
    &.is-spin svg {
      animation: eqp-spin 0.9s linear infinite;
    }
  }
  /* v1.6 数据大屏入口：深绿底 + 荧光屏标，悬停亮环，按下回弹 */
  .eqp-screen {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    height: 25px;
    padding: 0 9px;
    border: 1px solid var(--eq-petrol);
    border-radius: 3px;
    background: var(--eq-petrol);
    color: var(--eq-on-dark);
    font-family: var(--eq-sans);
    font-size: 11.5px;
    font-weight: 600;
    letter-spacing: 0.02em;
    line-height: 1;
    white-space: nowrap;
    cursor: pointer;
    transition: box-shadow 0.18s ease, transform 0.16s var(--eq-ease-spring), background 0.16s ease;

    svg {
      color: var(--eq-lime);
      transition: transform 0.22s var(--eq-ease-spring);
    }
    &:hover {
      box-shadow: 0 0 0 3px rgba(201, 235, 90, 0.3);
      svg {
        transform: translateY(-1px) scale(1.06);
      }
    }
    &:active {
      transform: scale(0.955);
    }
  }
  @keyframes eqp-spin {
    to {
      transform: rotate(360deg);
    }
  }

  /* ---------- 运营概览：内嵌仪表槽（比面板略深一档） ---------- */
  .eqp-ops-grid {
    display: grid;
    grid-template-columns: minmax(0, 1.7fr) minmax(0, 1fr);
    gap: 14px;
  }
  .eqp-panel {
    min-width: 0;
    display: flex;
    flex-direction: column;
    padding: 15px 16px 12px;
    border: 1px solid var(--eq-line-soft);
    border-radius: 4px;
    background: var(--eq-surface-2);
  }
  .eqp-panel__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 12px;
  }
  .eqp-panel__title {
    margin: 0;
    font-size: 13px;
    font-weight: 700;
    color: var(--eq-ink);
  }
  .eqp-panel__meta {
    font-family: var(--eq-mono);
    font-size: 10.5px;
    color: var(--eq-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  /* 借用申请趋势柱状图 */
  .eqp-chart {
    display: flex;
    flex: 1;
    gap: 8px;
    min-height: 196px;
  }
  .eqp-chart__yaxis {
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    width: 22px;
    padding: 16px 0 20px;
    font-family: var(--eq-mono);
    font-size: 10px;
    color: var(--eq-muted);
    text-align: right;
    font-variant-numeric: tabular-nums;
  }
  .eqp-chart__body {
    position: relative;
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }
  .eqp-chart__lines {
    position: absolute;
    inset: 16px 0 20px 0;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    pointer-events: none;

    i {
      height: 1px;
      background: rgba(18, 32, 27, 0.09);
    }
  }
  .eqp-chart__cols {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: stretch;
    gap: 4px;
    height: 100%;
  }
  .eqp-chart__col {
    display: flex;
    flex: 1;
    min-width: 0;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
  }
  /* 柱顶留 16px 放数值，柱体高度与 y 轴刻度严格对齐 */
  .eqp-chart__track {
    display: flex;
    flex: 1;
    width: 100%;
    padding-top: 16px;
  }
  .eqp-chart__plot {
    position: relative;
    display: flex;
    flex: 1;
    width: 100%;
    align-items: flex-end;
    justify-content: center;
  }
  .eqp-chart__val {
    position: absolute;
    left: 50%;
    margin-bottom: 3px;
    transform: translateX(-50%);
    font-family: var(--eq-mono);
    font-size: 10px;
    font-style: normal;
    line-height: 1;
    color: var(--eq-muted);
    transition: color 0.15s ease;
  }
  .eqp-chart__plot i {
    display: block;
    width: min(18px, 54%);
    border-radius: 1px 1px 0 0;
    background: #2c7c73;
    transition: height 0.45s cubic-bezier(0.4, 0, 0.2, 1), filter 0.15s ease;
  }
  .eqp-chart__col:hover {
    .eqp-chart__val {
      color: var(--eq-ink);
    }
    .eqp-chart__plot i {
      filter: brightness(0.9);
    }
  }
  .eqp-chart__col.is-peak {
    .eqp-chart__val {
      color: var(--eq-ink);
      font-weight: 700;
    }
    .eqp-chart__plot i {
      background: var(--eq-lime);
      box-shadow: inset 0 0 0 1px rgba(18, 32, 27, 0.6);
    }
  }
  .eqp-chart__x {
    height: 20px;
    font-family: var(--eq-mono);
    font-size: 9.5px;
    line-height: 20px;
    color: var(--eq-muted);
    white-space: nowrap;
    font-variant-numeric: tabular-nums;
  }

  /* 活跃度热力图 */
  .eqp-heat {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .eqp-heat__row {
    display: flex;
    flex-direction: column;
    gap: 5px;
  }
  .eqp-heat__label {
    font-family: var(--eq-mono);
    font-size: 10px;
    color: var(--eq-muted);
    font-variant-numeric: tabular-nums;
  }
  .eqp-heat__cells {
    display: grid;
    grid-template-columns: repeat(7, 1fr);
    gap: 5px;
  }
  .eqp-heat__cell {
    display: block;
    height: 30px;
    border-radius: 2px;
    background: #dce4de;
    transition: transform 0.15s ease, filter 0.15s ease;

    &:hover {
      transform: translateY(-1px);
      filter: brightness(0.94);
    }
  }
  .eqp-heat__stats {
    display: flex;
    justify-content: space-between;
    gap: 6px;
    padding: 12px 0 8px;
    margin-top: auto;
  }
  .eqp-heat__stat {
    display: flex;
    flex-direction: column;
    gap: 2px;

    b {
      font-family: var(--eq-num);
      font-size: 19px;
      font-weight: 400;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;
    }
    span {
      font-size: 11px;
      color: var(--eq-muted);
    }
  }
  .eqp-heat__foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding-top: 8px;
    border-top: 1px solid rgba(18, 32, 27, 0.1);
    font-size: 10.5px;
    color: var(--eq-muted);
  }
  .eqp-heat__scale {
    display: inline-flex;
    align-items: center;
    gap: 3px;

    i {
      width: 10px;
      height: 10px;
      border-radius: 1px;
    }
  }

  /* ---------- 主区 ---------- */
  .eqp-main {
    display: grid;
    grid-template-columns: minmax(0, 1.55fr) minmax(320px, 1fr);
    gap: 14px;
    align-items: start;
    padding-bottom: 8px;
  }
  .eqp-col {
    display: flex;
    flex-direction: column;
    gap: 14px;
    min-width: 0;
  }
  .eqp-card {
    background: var(--eq-surface);
    border: 1px solid var(--eq-line);
    border-radius: 6px;
    padding: 17px 18px 15px;
  }
  .eqp-card__head {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 13px;
  }
  .eqp-card__title {
    margin: 0;
    font-size: 14px;
    font-weight: 700;
    color: var(--eq-ink);
    white-space: nowrap;
  }
  .eqp-card__meta {
    font-family: var(--eq-mono);
    font-size: 10.5px;
    color: var(--eq-muted);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqp-card__link {
    font-size: 11.5px;
    color: var(--eq-teal);
    cursor: pointer;
  }

  /* 状态分布环形图 */
  .eqp-donuts {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 18px;
  }
  .eqp-donut-block {
    min-width: 0;
  }
  .eqp-donut-block__title {
    margin: 0 0 10px;
    font-size: 12px;
    font-weight: 650;
    color: var(--eq-secondary);
  }
  .eqp-donut-wrap {
    display: flex;
    align-items: center;
    gap: 16px;
  }
  .eqp-donut {
    position: relative;
    flex: 0 0 auto;
    width: 126px;
    height: 126px;
  }
  .eqp-donut svg {
    width: 100%;
    height: 100%;
    transform: rotate(-90deg);
  }
  .eqp-donut__track {
    stroke: var(--eq-line-soft);
  }
  .eqp-donut circle {
    transition: stroke-dasharray 0.5s ease;
  }
  .eqp-donut__center {
    position: absolute;
    inset: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;

    b {
      font-family: var(--eq-num);
      font-size: 23px;
      font-weight: 400;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;
    }
    span {
      font-size: 10.5px;
      color: var(--eq-muted);
    }
  }
  .eqp-dist {
    flex: 1;
    min-width: 0;
    margin: 0;
    padding: 0;
    list-style: none;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }
  .eqp-dist__item {
    display: grid;
    grid-template-columns: 8px minmax(0, 1fr) auto 42px;
    align-items: center;
    gap: 8px;
    font-size: 12px;
  }
  .eqp-dist__dot {
    width: 7px;
    height: 7px;
    border-radius: 1px;
  }
  .eqp-dist__label {
    color: var(--eq-text);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .eqp-dist__value {
    font-family: var(--eq-num);
    color: var(--eq-ink);
    font-weight: 500;
    font-variant-numeric: tabular-nums;
  }
  .eqp-dist__pct {
    font-family: var(--eq-mono);
    color: var(--eq-muted);
    font-size: 10.5px;
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  /* 排行面板 */
  .eqp-ranks {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 14px;
  }
  .eqp-rank {
    display: grid;
    grid-template-columns: 18px 112px minmax(0, 1fr) 56px;
    align-items: center;
    gap: 9px;
    padding: 7px 0;
  }
  .eqp-rank--plain {
    grid-template-columns: 66px minmax(0, 1fr) 64px;
  }
  .eqp-rank__no {
    font-family: var(--eq-mono);
    font-size: 10px;
    color: var(--eq-muted);
    text-align: center;
  }
  .eqp-rank__no--top {
    color: var(--eq-ink);
    font-weight: 700;
  }
  .eqp-rank__name {
    font-size: 12px;
    color: var(--eq-text);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqp-rank__bar {
    height: 4px;
    background: var(--eq-line-soft);
    border-radius: 1px;
    overflow: hidden;
  }
  .eqp-rank__bar i {
    display: block;
    height: 100%;
    background: #2c7c73;
    border-radius: 1px;
    transition: width 0.45s ease;
  }
  .eqp-rank__val {
    font-family: var(--eq-mono);
    font-size: 10.5px;
    color: var(--eq-muted);
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  .eqp-status {
    display: grid;
    grid-template-columns: 8px 62px minmax(0, 1fr) 86px;
    align-items: center;
    gap: 9px;
    padding: 7px 0;
  }
  .eqp-status__dot {
    width: 6px;
    height: 6px;
    border-radius: 1px;
  }
  .eqp-status__label {
    font-size: 12px;
    color: var(--eq-text);
  }
  .eqp-status__bar {
    height: 4px;
    background: var(--eq-line-soft);
    border-radius: 1px;
    overflow: hidden;
  }
  .eqp-status__bar i {
    display: block;
    height: 100%;
    border-radius: 1px;
    opacity: 0.85;
  }
  .eqp-status__val {
    font-family: var(--eq-mono);
    font-size: 10.5px;
    color: var(--eq-muted);
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  /* ---------- 侧栏 ---------- */
  .eqp-todo {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    padding: 8px 6px;
    border: none;
    border-radius: 3px;
    background: transparent;
    cursor: pointer;
    transition: background-color 0.16s ease;
  }
  .eqp-todo:hover {
    background: var(--eq-field);
  }
  .eqp-todo:focus-visible {
    outline: 2px solid var(--eq-teal);
    outline-offset: 1px;
  }
  .eqp-todo__num {
    flex: none;
    width: 32px;
    font-family: var(--eq-num);
    font-size: 20px;
    font-weight: 400;
    color: var(--eq-muted);
    text-align: center;
    font-variant-numeric: tabular-nums;
  }
  .eqp-todo__num--warn {
    color: var(--eq-danger);
  }
  .eqp-todo__label {
    flex: 1;
    text-align: left;
    font-size: 12px;
    color: var(--eq-text);
  }
  .eqp-todo__go {
    font-size: 11.5px;
    color: var(--eq-teal);
  }

  .eqp-notices {
    display: flex;
    flex-direction: column;
  }
  .eqp-notice {
    display: flex;
    gap: 9px;
    padding: 8px 0;
    border-bottom: 1px solid var(--eq-line-soft);
    cursor: pointer;
  }
  .eqp-notice:last-child {
    border-bottom: none;
  }
  .eqp-notice__dot {
    flex: none;
    width: 5px;
    height: 5px;
    margin-top: 5px;
    border-radius: 1px;
    background: #A9B5AE;
  }
  .eqp-notice__dot--unread {
    background: var(--eq-teal);
  }
  .eqp-notice__body {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 10px;
    min-width: 0;
    flex: 1;
  }
  .eqp-notice__title {
    font-size: 12px;
    color: var(--eq-text);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .eqp-notice__time {
    flex: none;
    font-family: var(--eq-mono);
    font-size: 10px;
    color: var(--eq-muted);
  }

  /* 智能助手：荧光标签黄绿卡片，作为全页唯一高亮块 */
  .eqp-ai {
    padding: 16px 17px;
    border: 1px solid var(--eq-ink);
    border-radius: 5px;
    background: var(--eq-lime);
    color: var(--eq-ink);
    cursor: pointer;
    transition: background-color 0.16s ease;
  }
  .eqp-ai:hover {
    background: #bde04c;
  }
  .eqp-ai__head {
    display: flex;
    align-items: center;
    gap: 9px;
  }
  .eqp-ai__logo {
    width: 25px;
    height: 25px;
    border-radius: 3px;
    background: var(--eq-ink);
    color: var(--eq-lime);
    font-family: var(--eq-mono);
    font-size: 10px;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  .eqp-ai__title {
    font-size: 13px;
    font-weight: 750;
    color: var(--eq-ink);
  }
  .eqp-ai__desc {
    margin: 9px 0 8px;
    font-size: 12px;
    line-height: 1.6;
    color: rgba(18, 32, 27, 0.78);
  }
  .eqp-ai__link {
    font-size: 11.5px;
    font-weight: 750;
    color: var(--eq-ink);
  }

  .eqp-empty {
    margin: 8px 0 4px;
    font-size: 12px;
    color: var(--eq-muted);
  }

  /* ================================================================
     v1.6 台面动效：示波活体、读数滚动、图表入场、信号微交互
     ================================================================ */

  /* 扫频光带：8 秒一次自左向右扫过仪表带，扫完停顿，像频谱仪扫频 */
  .eqp-hero__scan {
    position: absolute;
    top: -25%;
    bottom: -25%;
    left: 0;
    z-index: 0;
    width: 22%;
    pointer-events: none;
    background: linear-gradient(
      90deg,
      transparent 0%,
      rgba(201, 235, 90, 0.05) 50%,
      rgba(201, 235, 90, 0.14) 88%,
      rgba(201, 235, 90, 0.34) 98%,
      transparent 100%
    );
    transform: translateX(-160%) skewX(-16deg);
    animation: eq-scan-band 8s cubic-bezier(0.45, 0, 0.55, 1) 0.9s infinite;
  }

  /* 示波器活体：底迹描线 → 能量束循环跑动 → 探头光点沿轨迹巡航 */
  .eqp-hero__scope {
    .trace {
      stroke-dasharray: 1;
      stroke-dashoffset: 1;
      animation: eq-trace-draw 1.8s cubic-bezier(0.22, 1, 0.36, 1) 0.3s both;
    }
    .beam {
      stroke: #ffffff;
      stroke-width: 2.2;
      stroke-dasharray: 6 94;
      opacity: 0.9;
      animation: eq-beam-run 4.6s linear 2s infinite;
    }
    .node {
      transform-box: fill-box;
      transform-origin: center;
      animation: eq-breathe 3.2s ease-in-out infinite;
    }
    .node--b {
      animation-delay: 0.7s;
    }
    .probe {
      filter: drop-shadow(0 0 5px rgba(201, 235, 90, 0.95));
      animation: eq-breathe 1.4s ease-in-out infinite;
    }
  }

  /* 首屏文案逐级落位 */
  .eqp-hero__eyebrow {
    animation: eq-rise-in 0.55s var(--eq-ease-out) 0.12s backwards;
    i {
      animation: eq-breathe 2.2s ease-in-out infinite;
    }
  }
  .eqp-hero__title {
    animation: eq-rise-in 0.62s var(--eq-ease-out) 0.18s backwards;
  }
  .eqp-hero__desc {
    animation: eq-rise-in 0.62s var(--eq-ease-out) 0.26s backwards;
  }
  .eqp-hero__search {
    animation: eq-rise-in 0.62s var(--eq-ease-out) 0.34s backwards;
  }
  .eqp-hero__side {
    animation: eq-rise-in 0.66s var(--eq-ease-out) 0.3s backwards;
  }

  /* KPI 读数带：六格依次上浮，数字同步滚动 */
  .eqp-kpi {
    animation: eq-rise-in 0.55s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 46ms + 140ms);
  }

  /* 服务入口：交错入场 + 悬停扫光 + 左侧信号竖线 */
  .eqp-service {
    position: relative;
    overflow: hidden;
    animation: eq-rise-in 0.5s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 34ms + 240ms);

    &::before {
      content: '';
      position: absolute;
      inset: 0;
      z-index: 0;
      pointer-events: none;
      background: linear-gradient(100deg, transparent 22%, rgba(201, 235, 90, 0.38) 50%, transparent 78%);
      transform: translateX(-110%);
      transition: transform 0.6s var(--eq-ease-out);
    }
    &::after {
      content: '';
      position: absolute;
      left: 0;
      top: 0;
      bottom: 0;
      z-index: 2;
      width: 2px;
      background: var(--eq-ink);
      transform: scaleY(0);
      transform-origin: 50% 0;
      transition: transform 0.28s var(--eq-ease-out);
    }
    &:hover::before {
      transform: translateX(110%);
    }
    &:hover::after {
      transform: scaleY(1);
    }
    &:hover .eqp-service__icon {
      transform: translateY(-1px);
    }
  }
  .eqp-service > * {
    position: relative;
    z-index: 1;
  }
  .eqp-service__icon {
    transition: background-color 0.16s ease, color 0.16s ease, border-color 0.16s ease, transform 0.25s var(--eq-ease-out);
  }

  /* 在线状态点：每次同步成功（重挂载）触发一次声呐环；失败则呼吸闪烁 */
  .eqp-chip__dot.is-ok {
    animation: eq-ping 1.3s var(--eq-ease-out) both;
  }
  .eqp-chip__dot.is-bad {
    animation: eq-breathe 1.2s ease-in-out infinite;
  }

  /* 借用趋势：柱体从底部生长，数值延迟浮现，峰值柱呼吸高亮 */
  .eqp-chart__plot i {
    position: relative;
    transform-origin: 50% 100%;
    animation: eq-bar-grow 0.72s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 26ms + 80ms);
  }
  .eqp-chart__val {
    animation: eq-fade-in 0.4s ease backwards;
    animation-delay: calc(var(--i, 0) * 26ms + 520ms);
  }
  .eqp-chart__col.is-peak .eqp-chart__plot i::after {
    content: '';
    position: absolute;
    inset: 0;
    background: var(--eq-lime);
    opacity: 0;
    animation: eqp-peak-glow 2.6s ease-in-out 1.3s infinite;
  }
  @keyframes eqp-peak-glow {
    0%,
    100% {
      opacity: 0;
    }
    50% {
      opacity: 0.5;
      box-shadow: 0 0 12px 2px rgba(201, 235, 90, 0.65);
    }
  }

  /* 活跃度热力图：LED 点阵自左上到右下逐格点亮 */
  .eqp-heat__cell {
    animation: eq-led-on 0.5s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 24ms + 260ms);
  }

  /* 状态分布环形图：分段依次长出 + 外圈雷达扫描弧 */
  .eqp-donut__seg {
    animation: eq-donut-grow 0.95s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 110ms + 260ms);
  }
  .eqp-donut__sweep {
    stroke: var(--eq-teal);
    opacity: 0.5;
    stroke-dasharray: 22 368;
    transform-origin: 70px 70px;
    animation: eq-spin 6.5s linear infinite;
  }

  /* 排行 / 状态条：整行上浮 + 进度条从左侧生长 + 高光慢扫 */
  .eqp-rank,
  .eqp-status {
    animation: eq-rise-in 0.5s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 46ms + 220ms);
  }
  .eqp-rank__bar i,
  .eqp-status__bar i {
    position: relative;
    overflow: hidden;
    transform-origin: 0 50%;
    animation: eq-bar-grow-x 0.8s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 46ms + 320ms);

    &::after {
      content: '';
      position: absolute;
      top: 0;
      bottom: 0;
      left: 0;
      width: 45%;
      background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.55), transparent);
      transform: translateX(-130%);
      animation: eq-sheen-x 3.4s var(--eq-ease-io) infinite;
      animation-delay: calc(var(--i, 0) * 200ms + 1.5s);
    }
  }

  /* 我的待办：逐行入场，警示读数心跳，hover 时「处理」右滑 */
  .eqp-todo {
    animation: eq-rise-in 0.45s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 48ms + 460ms);
  }
  .eqp-todo__num--warn {
    transform-origin: 50% 50%;
    animation: eq-beat 2.8s var(--eq-ease-io) infinite;
  }
  .eqp-todo__go {
    transition: transform 0.2s var(--eq-ease-out), color 0.16s ease;
  }
  .eqp-todo:hover .eqp-todo__go {
    transform: translateX(3px);
  }

  /* 最新通知：逐条浮现，未读点呼吸 */
  .eqp-notice {
    animation: eq-rise-in 0.45s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 46ms + 380ms);
    transition: background-color 0.16s ease;
  }
  .eqp-notice:hover {
    background: var(--eq-field);
  }
  .eqp-notice__dot--unread {
    animation: eqp-ping-teal 2.6s ease-out 1.2s infinite;
  }
  @keyframes eqp-ping-teal {
    0% {
      box-shadow: 0 0 0 0 rgba(20, 101, 95, 0.5);
    }
    75%,
    100% {
      box-shadow: 0 0 0 5px rgba(20, 101, 95, 0);
    }
  }

  /* 智能助手卡：全页唯一高亮块 —— 斜向光束周期性掠过 + 闪烁光标 */
  .eqp-ai {
    position: relative;
    overflow: hidden;
    transition: transform 0.26s var(--eq-ease-out), background-color 0.16s ease;
    animation: eq-rise-in 0.5s var(--eq-ease-out) 0.55s backwards;

    &::after {
      content: '';
      position: absolute;
      top: 0;
      bottom: 0;
      left: 0;
      width: 36%;
      pointer-events: none;
      background: linear-gradient(100deg, transparent, rgba(255, 255, 255, 0.55), transparent);
      transform: translateX(-150%) skewX(-18deg);
      animation: eqp-ai-beam 5.4s ease-in-out 1.6s infinite;
    }
    &:hover {
      transform: translateY(-2px);
      background: #bde04c;
    }
    &:hover .eqp-ai__logo {
      transform: rotate(-6deg) scale(1.08);
    }
  }
  .eqp-ai__logo {
    transition: transform 0.3s var(--eq-ease-spring);
  }
  .eqp-ai__caret {
    display: inline-block;
    width: 6px;
    height: 11px;
    margin-left: 5px;
    vertical-align: -1px;
    background: var(--eq-ink);
    animation: eq-blink 1.1s steps(1) infinite;
  }
  @keyframes eqp-ai-beam {
    0% {
      transform: translateX(-150%) skewX(-18deg);
    }
    45%,
    100% {
      transform: translateX(430%) skewX(-18deg);
    }
  }

  @media (max-width: 1200px) {
    .eqp-kpis {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }
    .eqp-kpi {
      border-left: 1px solid var(--eq-line-soft);
      border-top: 1px solid var(--eq-line-soft);
    }
    .eqp-kpi:nth-child(3n + 1) {
      border-left: 0;
    }
    .eqp-kpi:nth-child(-n + 3) {
      border-top: 0;
    }
    .eqp-services {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
    .eqp-service {
      border-left: 1px solid var(--eq-line-soft);
      border-top: 1px solid var(--eq-line-soft);
    }
    .eqp-service:nth-child(2n + 1) {
      border-left: 0;
    }
    .eqp-service:nth-child(-n + 2) {
      border-top: 0;
    }
    .eqp-ops-grid,
    .eqp-main {
      grid-template-columns: 1fr;
    }
  }
  @media (max-width: 760px) {
    .eqp-hero {
      flex-direction: column;
      padding: 20px 18px 18px;
      gap: 16px;
    }
    .eqp-hero__scope {
      display: none;
    }
    .eqp-hero__side {
      width: auto;
      flex-direction: row;
      flex-wrap: wrap;
      align-items: center;
      gap: 8px 16px;
      padding-left: 0;
      padding-top: 13px;
      border-left: none;
      border-top: 1px solid rgba(233, 239, 233, 0.16);
    }
    .eqp-hero__date {
      align-items: center;
      gap: 8px;
    }
    .eqp-hero__year {
      width: auto;
    }
    .eqp-hero__todo {
      margin-top: 0;
      margin-left: auto;
      padding-top: 0;
    }
    .eqp-kpis {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
    .eqp-kpi {
      border-left: 1px solid var(--eq-line-soft);
      border-top: 1px solid var(--eq-line-soft);
    }
    .eqp-kpi:nth-child(n) {
      border-left: 1px solid var(--eq-line-soft);
    }
    .eqp-kpi:nth-child(2n + 1) {
      border-left: 0;
    }
    .eqp-kpi:nth-child(-n + 2) {
      border-top: 0;
    }
    .eqp-block {
      padding: 17px 15px 17px;
    }
    .eqp-block__head {
      flex-direction: column;
      gap: 10px;
    }
    .eqp-block__sub {
      margin-left: 22px;
    }
    .eqp-ops {
      justify-content: flex-start;
    }
    .eqp-services {
      grid-template-columns: 1fr;
    }
    .eqp-service {
      border-left: 0;
      border-top: 1px solid var(--eq-line-soft);
    }
    .eqp-service:nth-child(n) {
      border-left: 0;
    }
    .eqp-service:first-child {
      border-top: 0;
    }
    .eqp-donuts,
    .eqp-ranks {
      grid-template-columns: 1fr;
    }
    .eqp-donut-wrap {
      gap: 14px;
    }
    .eqp-rank {
      grid-template-columns: 18px minmax(0, 92px) minmax(0, 1fr) 52px;
    }
    .eqp-rank--plain {
      grid-template-columns: 56px minmax(0, 1fr) 58px;
    }
    .eqp-status {
      grid-template-columns: 8px 58px minmax(0, 1fr) 78px;
    }
    .eqp-main {
      gap: 12px;
    }
  }
</style>
