<template>
  <div class="eq-board">
    <header class="eq-board__head">
      <div>
        <h1 class="eq-board__title">实验室资源运营看板</h1>
        <p class="eq-board__sub">设备 · 场地 · 耗材 · 资产全生命周期 · 数据截至 {{ updatedAt }}</p>
      </div>
      <a-button class="eq-board__refresh" size="small" :loading="loading" @click="load">刷新</a-button>
    </header>

    <section class="eq-board__kpis">
      <div v-for="k in kpis" :key="k.label" class="eq-board__kpi">
        <span class="eq-board__kpi-label">{{ k.label }}</span>
        <span class="eq-board__kpi-value">{{ k.value }}</span>
        <span class="eq-board__kpi-hint">{{ k.hint }}</span>
      </div>
    </section>

    <section class="eq-board__grid">
      <div class="eq-board__panel">
        <h3 class="eq-board__panel-title">设备状态分布</h3>
        <div v-for="item in equipmentStatus" :key="item.status" class="eq-board__row">
          <span class="eq-board__row-label">{{ EQUIPMENT_STATUS[item.status] || item.status }}</span>
          <span class="eq-board__bar"><i :style="{ width: percent(item.cnt, maxEquipment), background: statusColor(item.status) }"></i></span>
          <span class="eq-board__row-value">{{ item.cnt }} 类 / {{ item.total }} 台</span>
        </div>
      </div>

      <div class="eq-board__panel">
        <h3 class="eq-board__panel-title">近 14 天借用申请</h3>
        <div class="eq-board__trend">
          <div v-for="item in applyTrend" :key="item.day" class="eq-board__trend-item">
            <span class="eq-board__trend-value">{{ item.cnt }}</span>
            <span class="eq-board__trend-bar" :style="{ height: percent(item.cnt, maxTrend) }"></span>
            <span class="eq-board__trend-day">{{ item.day }}</span>
          </div>
          <p v-if="!applyTrend.length" class="eq-board__empty">暂无借用数据</p>
        </div>
      </div>

      <div class="eq-board__panel">
        <h3 class="eq-board__panel-title">场地预约热度 TOP5</h3>
        <div v-for="(item, index) in roomTop" :key="item.name" class="eq-board__row">
          <span class="eq-board__rank">{{ index + 1 }}</span>
          <span class="eq-board__row-label eq-board__row-label--wide">{{ item.name }}</span>
          <span class="eq-board__bar"><i :style="{ width: percent(item.cnt, maxRoom) }"></i></span>
          <span class="eq-board__row-value">{{ item.cnt }} 次</span>
        </div>
        <p v-if="!roomTop.length" class="eq-board__empty">暂无预约数据</p>
      </div>

      <div class="eq-board__panel">
        <h3 class="eq-board__panel-title">耗材领用 TOP5</h3>
        <div v-for="(item, index) in consumableTop" :key="item.name" class="eq-board__row">
          <span class="eq-board__rank">{{ index + 1 }}</span>
          <span class="eq-board__row-label eq-board__row-label--wide">{{ item.name }}</span>
          <span class="eq-board__bar"><i :style="{ width: percent(item.total, maxConsumable) }"></i></span>
          <span class="eq-board__row-value">{{ item.total }}</span>
        </div>
        <p v-if="!consumableTop.length" class="eq-board__empty">暂无领用数据</p>
      </div>

      <div class="eq-board__panel">
        <h3 class="eq-board__panel-title">近 6 个月维修成本</h3>
        <div class="eq-board__trend">
          <div v-for="item in repairCost" :key="item.month" class="eq-board__trend-item">
            <span class="eq-board__trend-value">{{ item.cost }}</span>
            <span class="eq-board__trend-bar eq-board__trend-bar--orange" :style="{ height: percent(item.cost, maxRepair) }"></span>
            <span class="eq-board__trend-day">{{ item.month }}</span>
          </div>
          <p v-if="!repairCost.length" class="eq-board__empty">暂无维修数据</p>
        </div>
      </div>

      <div class="eq-board__panel">
        <h3 class="eq-board__panel-title">待办提醒</h3>
        <div class="eq-board__todo">
          <div class="eq-board__todo-item">
            <span class="eq-board__todo-num">{{ summary.pendingBookingCount || 0 }}</span>
            <span>场地预约待审核</span>
          </div>
          <div class="eq-board__todo-item">
            <span class="eq-board__todo-num">{{ summary.pendingTransferCount || 0 }}</span>
            <span>资产调拨待审批</span>
          </div>
          <div class="eq-board__todo-item">
            <span class="eq-board__todo-num">{{ summary.pendingDisposalCount || 0 }}</span>
            <span>报废单待鉴定</span>
          </div>
          <div class="eq-board__todo-item">
            <span class="eq-board__todo-num eq-board__todo-num--warn">{{ summary.lowStockCount || 0 }}</span>
            <span>耗材低于预警线</span>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script lang="ts" name="eqboard-index" setup>
  import { ref, computed, onMounted, onUnmounted } from 'vue';
  import { getOverview } from './EqBoard.api';

  const EQUIPMENT_STATUS: Record<string, string> = { '1': '正常', '2': '维修中', '3': '停用', '4': '报废' };
  const loading = ref(false);
  const summary = ref<Record<string, any>>({});
  const equipmentStatus = ref<any[]>([]);
  const applyTrend = ref<any[]>([]);
  const roomTop = ref<any[]>([]);
  const repairCost = ref<any[]>([]);
  const consumableTop = ref<any[]>([]);
  const updatedAt = ref('');
  let timer: any = null;

  const kpis = computed(() => [
    { label: '在册设备', value: summary.value.equipmentTotal ?? 0, hint: `${summary.value.equipmentCount ?? 0} 种` },
    { label: '开放场地', value: summary.value.roomCount ?? 0, hint: '实验室 / 机房 / 会议室' },
    { label: '耗材品类', value: summary.value.consumableCount ?? 0, hint: `低库存 ${summary.value.lowStockCount ?? 0} 项` },
    { label: '在借设备', value: summary.value.onLoanCount ?? 0, hint: `累计申请 ${summary.value.applyCount ?? 0} 单` },
    { label: '今日预约', value: summary.value.todayBookingCount ?? 0, hint: `待审核 ${summary.value.pendingBookingCount ?? 0} 单` },
    { label: '本月维修成本', value: summary.value.monthRepairCost ?? 0, hint: '元' },
  ]);

  const maxEquipment = computed(() => Math.max(...equipmentStatus.value.map((i) => Number(i.cnt) || 0), 1));
  const maxTrend = computed(() => Math.max(...applyTrend.value.map((i) => Number(i.cnt) || 0), 1));
  const maxRoom = computed(() => Math.max(...roomTop.value.map((i) => Number(i.cnt) || 0), 1));
  const maxConsumable = computed(() => Math.max(...consumableTop.value.map((i) => Number(i.total) || 0), 1));
  const maxRepair = computed(() => Math.max(...repairCost.value.map((i) => Number(i.cost) || 0), 1));

  function percent(value, max) {
    const n = Number(value) || 0;
    return `${Math.max(Math.round((n / (max || 1)) * 100), n > 0 ? 6 : 0)}%`;
  }
  function statusColor(status) {
    return { '1': '#1E8E5A', '2': '#C2760A', '3': '#8A9199', '4': '#CF222E' }[status] || '#0969DA';
  }

  function load() {
    loading.value = true;
    getOverview()
      .then((res: any) => {
        const data = res || {};
        summary.value = data.summary || {};
        equipmentStatus.value = data.equipmentStatus || [];
        applyTrend.value = data.applyTrend || [];
        roomTop.value = data.roomTop || [];
        repairCost.value = data.repairCost || [];
        consumableTop.value = data.consumableTop || [];
        updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false });
      })
      .finally(() => {
        loading.value = false;
      });
  }

  onMounted(() => {
    load();
    timer = setInterval(load, 60000);
  });
  onUnmounted(() => timer && clearInterval(timer));
</script>

<style lang="less" scoped>
  .eq-board {
    min-height: calc(100vh - 120px);
    padding: 22px 24px 28px;
    border-radius: 10px;
    background: #0d1117;
    color: #e6edf3;
  }
  .eq-board__head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    margin-bottom: 18px;
  }
  .eq-board__title {
    margin: 0;
    font-size: 22px;
    font-weight: 600;
    letter-spacing: 0.5px;
    color: #fff;
  }
  .eq-board__sub {
    margin: 6px 0 0;
    color: #8b949e;
    font-size: 12px;
  }
  .eq-board__refresh {
    background: transparent;
    border-color: #30363d;
    color: #8b949e;
  }
  .eq-board__kpis {
    display: grid;
    grid-template-columns: repeat(6, 1fr);
    gap: 12px;
    margin-bottom: 16px;
  }
  .eq-board__kpi {
    padding: 14px 16px;
    border: 1px solid #21262d;
    border-radius: 8px;
    background: #161b22;
  }
  .eq-board__kpi-label {
    display: block;
    color: #8b949e;
    font-size: 12px;
  }
  .eq-board__kpi-value {
    display: block;
    margin: 6px 0 2px;
    color: #fff;
    font-size: 26px;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
  }
  .eq-board__kpi-hint {
    display: block;
    color: #6e7681;
    font-size: 11px;
  }
  .eq-board__grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 12px;
  }
  .eq-board__panel {
    min-height: 220px;
    padding: 16px 18px;
    border: 1px solid #21262d;
    border-radius: 8px;
    background: #161b22;
  }
  .eq-board__panel-title {
    margin: 0 0 14px;
    color: #e6edf3;
    font-size: 14px;
    font-weight: 500;
  }
  .eq-board__row {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 12px;
    font-size: 12px;
  }
  .eq-board__rank {
    width: 16px;
    color: #6e7681;
    font-variant-numeric: tabular-nums;
  }
  .eq-board__row-label {
    width: 76px;
    flex: 0 0 auto;
    color: #c9d1d9;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .eq-board__row-label--wide {
    width: 130px;
  }
  .eq-board__bar {
    flex: 1;
    height: 6px;
    overflow: hidden;
    border-radius: 3px;
    background: #21262d;
  }
  .eq-board__bar i {
    display: block;
    height: 100%;
    border-radius: 3px;
    background: #0969da;
    transition: width 0.4s ease;
  }
  .eq-board__row-value {
    min-width: 78px;
    text-align: right;
    color: #8b949e;
    font-variant-numeric: tabular-nums;
  }
  .eq-board__trend {
    display: flex;
    align-items: flex-end;
    gap: 6px;
    min-height: 150px;
  }
  .eq-board__trend-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
  }
  .eq-board__trend-value {
    color: #8b949e;
    font-size: 11px;
    font-variant-numeric: tabular-nums;
  }
  .eq-board__trend-bar {
    width: 70%;
    min-height: 4px;
    border-radius: 2px 2px 0 0;
    background: #0969da;
    transition: height 0.4s ease;
  }
  .eq-board__trend-bar--orange {
    background: #c2760a;
  }
  .eq-board__trend-day {
    color: #6e7681;
    font-size: 10px;
  }
  .eq-board__todo {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
  }
  .eq-board__todo-item {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 12px;
    border: 1px solid #21262d;
    border-radius: 6px;
    background: #0d1117;
    color: #8b949e;
    font-size: 12px;
  }
  .eq-board__todo-num {
    color: #fff;
    font-size: 22px;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
  }
  .eq-board__todo-num--warn {
    color: #cf222e;
  }
  .eq-board__empty {
    margin: 24px 0;
    color: #6e7681;
    font-size: 12px;
    text-align: center;
  }
  @media (max-width: 1200px) {
    .eq-board__kpis {
      grid-template-columns: repeat(3, 1fr);
    }
    .eq-board__grid {
      grid-template-columns: repeat(2, 1fr);
    }
  }
  @media (max-width: 768px) {
    .eq-board {
      padding: 16px 12px 20px;
    }
    .eq-board__kpis,
    .eq-board__grid {
      grid-template-columns: 1fr 1fr;
    }
  }
</style>
