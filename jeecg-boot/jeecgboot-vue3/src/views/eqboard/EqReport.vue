<template>
  <div class="eq-report">
    <header class="eq-page-head eq-report__head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">统计报表</h1>
        <p class="eq-page-head__sub">设备利用率 · 借用 TOP10 · 维修费用 · 数据截至 {{ updatedAt }}</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button :loading="loading" @click="load">刷新</a-button>
        <a-button v-auth="'eqreport:eq_report:export'" type="primary" :loading="exporting" @click="onExport">
          导出 Excel
        </a-button>
      </div>
    </header>

    <div v-if="loading && !loaded" class="eq-report__state"><a-spin /></div>
    <div v-else-if="loadError" class="eq-report__state">
      <p>报表加载失败，请检查网络后重试</p>
      <a-button size="small" @click="load">重试</a-button>
    </div>

    <template v-else>
      <section class="eq-report__kpis">
        <div v-for="(k, i) in kpis" :key="k.label" class="eq-report__kpi" :style="{ '--i': i }">
          <span class="eq-report__kpi-top">
            <span class="eq-report__kpi-label">{{ k.label }}</span>
            <span class="eq-report__kpi-idx">{{ String(i + 1).padStart(2, '0') }}</span>
          </span>
          <span class="eq-report__kpi-value" :class="k.tone ? `is-${k.tone}` : ''">
            <EqCountUp
              :value="k.value"
              :prefix="k.prefix || ''"
              :decimals="k.decimals || 0"
              :delay="150 + i * 62"
              :duration="860"
            />
          </span>
          <span class="eq-report__kpi-hint">{{ k.hint }}</span>
        </div>
      </section>

      <section class="eq-report__panel">
        <div class="eq-report__panel-head">
          <h3>设备利用率 TOP20</h3>
          <span>借用数量 ÷ 设备总量，含已通过、已借出、已归还、已超期</span>
        </div>
        <div v-if="!report.utilization.length" class="eq-report__empty">暂无设备数据</div>
        <div v-else class="eq-report__table-wrap">
          <table class="eq-report__table">
            <thead>
              <tr>
                <th class="is-rank">#</th>
                <th>设备编号</th>
                <th>设备名称</th>
                <th class="is-num">设备总量</th>
                <th class="is-num">借用数量</th>
                <th class="is-util">利用率</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(item, index) in report.utilization" :key="item.code || item.name" :style="{ '--i': index }">
                <td class="is-rank">{{ index + 1 }}</td>
                <td class="is-code">{{ item.code || '—' }}</td>
                <td class="is-name">{{ item.name }}</td>
                <td class="is-num">{{ item.totalNum }}</td>
                <td class="is-num">{{ item.borrowNum }}</td>
                <td class="is-util">
                  <div class="eq-report__util">
                    <span class="eq-report__util-bar"><i :style="{ width: barWidth(item.rate), '--i': index }"></i></span>
                    <span class="eq-report__util-value">
                      <EqCountUp :value="Number(item.rate) || 0" :decimals="1" suffix="%" :duration="760" :delay="260 + index * 28" />
                    </span>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="eq-report__grid">
        <div class="eq-report__panel">
          <div class="eq-report__panel-head">
            <h3>设备借用 TOP10</h3>
            <span>按申请单数排序</span>
          </div>
          <div v-if="!report.borrowTop10.length" class="eq-report__empty">暂无借用数据</div>
          <div v-else class="eq-report__rank-list">
            <div
              v-for="(item, index) in report.borrowTop10"
              :key="item.name"
              class="eq-report__rank-item"
              :style="{ '--i': index }"
            >
              <span class="eq-report__rank">{{ index + 1 }}</span>
              <span class="eq-report__rank-name" :title="item.name">{{ item.name }}</span>
              <span class="eq-report__rank-bar"><i :style="{ width: barWidth((item.cnt / maxBorrow) * 100), '--i': index }"></i></span>
              <span class="eq-report__rank-value">{{ item.cnt }} 单 / {{ item.totalNum }} 台</span>
            </div>
          </div>
        </div>

        <div class="eq-report__panel">
          <div class="eq-report__panel-head">
            <h3>近 12 个月维修费用</h3>
            <span>按维修完成日期归集</span>
          </div>
          <div v-if="!report.repairMonthly.length" class="eq-report__empty">暂无维修数据</div>
          <div v-else class="eq-report__table-wrap">
            <table class="eq-report__table">
              <thead>
                <tr>
                  <th>月份</th>
                  <th class="is-num">维修次数</th>
                  <th class="is-num">维修费用（元）</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(item, index) in report.repairMonthly" :key="item.month" :style="{ '--i': index }">
                  <td>{{ item.month }}</td>
                  <td class="is-num">{{ item.cnt }}</td>
                  <td class="is-num">{{ money(item.cost) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <footer class="eq-report__foot">
        <span>报表按全校口径统计，数据范围与平台首页一致；导出含三个工作表。</span>
      </footer>
    </template>
  </div>
</template>

<script lang="ts" name="eqboard-eqReport" setup>
  import { computed, onMounted, reactive, ref } from 'vue';
  import { defHttp } from '/@/utils/http/axios';
  import { downloadByData } from '/@/utils/file/download';
  import { useMessage } from '/@/hooks/web/useMessage';
  import EqCountUp from '/@/views/equipment/components/EqCountUp.vue';
  import { getReport, getExportUrl } from './EqReport.api';

  const { createMessage } = useMessage();
  const loading = ref(false);
  const loaded = ref(false);
  const loadError = ref(false);
  const exporting = ref(false);
  const updatedAt = ref('—');

  const report = reactive<{
    summary: Recordable;
    utilization: Recordable[];
    borrowTop10: Recordable[];
    repairMonthly: Recordable[];
  }>({ summary: {}, utilization: [], borrowTop10: [], repairMonthly: [] });

  const maxBorrow = computed(() => Math.max(...report.borrowTop10.map((i) => Number(i.cnt) || 0), 1));

  const kpis = computed(() => {
    const s = report.summary || {};
    return [
      { label: '设备总量', value: Number(s.equipmentTotal) || 0, hint: `${num(s.equipmentCount)} 类在用设备` },
      { label: '本年借用申请', value: Number(s.yearApplyCount) || 0, hint: '按申请单统计' },
      { label: '当前在借', value: Number(s.onLoanCount) || 0, hint: '已借出 + 超期未还（单）' },
      { label: '超期未还', value: Number(s.overdueCount) || 0, hint: '需催还', tone: Number(s.overdueCount) > 0 ? 'danger' : '' },
      { label: '场地爽约', value: Number(s.noShowCount) || 0, hint: `已通过未签到 ${num(s.bookingApprovedCount)} 条` },
      { label: '本年维修费用', value: Number(s.yearRepairCost) || 0, prefix: '¥', decimals: 2, hint: '按维修完成日期归集' },
    ];
  });

  function num(value: any) {
    return Number(value ?? 0).toLocaleString('zh-CN');
  }

  function money(value: any) {
    return Number(value ?? 0).toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 2 });
  }

  function barWidth(value: any) {
    const n = Number(value) || 0;
    return `${Math.max(0, Math.min(n, 100))}%`;
  }

  async function load() {
    loading.value = true;
    loadError.value = false;
    try {
      const res: any = await getReport();
      report.summary = res?.summary || {};
      report.utilization = res?.utilization || [];
      report.borrowTop10 = res?.borrowTop10 || [];
      report.repairMonthly = res?.repairMonthly || [];
      loaded.value = true;
      updatedAt.value = new Date().toLocaleString('zh-CN', { hour12: false });
    } catch {
      loadError.value = true;
    } finally {
      loading.value = false;
    }
  }

  async function onExport() {
    exporting.value = true;
    try {
      const data: any = await defHttp.get(
        { url: getExportUrl, responseType: 'blob' },
        { isTransformResponse: false }
      );
      if (!data || data.size === 0) {
        createMessage.warning('导出失败，请稍后重试');
        return;
      }
      downloadByData(data, `LabShare统计报表-${new Date().toISOString().slice(0, 10)}.xlsx`);
    } catch {
      createMessage.error('导出失败，请稍后重试');
    } finally {
      exporting.value = false;
    }
  }

  onMounted(load);
</script>

<style lang="less" scoped>
  .eq-report {
    max-width: 1440px;
    margin: 0 auto;
    padding: 0 0 8px;

    &__state {
      padding: 80px 0;
      text-align: center;
      color: var(--eq-muted);
      font-size: 13px;
    }

    /* 一条连续读数带，不再是一排独立白卡 */
    &__kpis {
      display: grid;
      grid-template-columns: repeat(6, minmax(0, 1fr));
      gap: 0;
      margin-bottom: 14px;
      border: 1px solid var(--eq-line);
      border-radius: 6px;
      background: var(--eq-surface);
      overflow: hidden;
    }

    &__kpi {
      display: flex;
      flex-direction: column;
      gap: 6px;
      padding: 14px 17px;
      border-left: 1px solid var(--eq-line-soft);
      background: transparent;
      transition: background-color 0.16s ease;
    }

    &__kpi:first-child {
      border-left: 0;
    }

    &__kpi:hover {
      background: var(--eq-field);
    }

    &__kpi-top {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
    }

    &__kpi-label {
      font-size: 12px;
      color: var(--eq-secondary);
    }

    &__kpi-idx {
      font-family: var(--eq-mono);
      font-size: 9.5px;
      letter-spacing: 0.08em;
      color: #8a9790;
    }

    &__kpi-value {
      font-family: var(--eq-num);
      font-size: 28px;
      font-weight: 400;
      line-height: 1.05;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;

      &.is-danger {
        color: var(--eq-danger);
      }
    }

    &__kpi-hint {
      font-size: 11.5px;
      color: var(--eq-muted);
    }

    &__grid {
      display: grid;
      grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
      gap: 14px;
      margin-top: 14px;
    }

    &__panel {
      padding: 17px 18px 17px;
      background: var(--eq-surface);
      border: 1px solid var(--eq-line);
      border-radius: 6px;
    }

    &__panel-head {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 13px;

      h3 {
        display: flex;
        align-items: center;
        gap: 11px;
        margin: 0;
        font-size: 14px;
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

      span {
        font-family: var(--eq-mono);
        font-size: 10.5px;
        color: var(--eq-muted);
      }
    }

    &__table-wrap {
      overflow-x: auto;
    }

    &__table {
      width: 100%;
      border-collapse: collapse;
      font-size: 12.5px;
      color: var(--eq-secondary);

      th,
      td {
        padding: 10px 10px;
        border-bottom: 1px solid var(--eq-line-soft);
        text-align: left;
        white-space: nowrap;
      }

      th {
        font-weight: 650;
        font-size: 12px;
        color: var(--eq-secondary);
        background: var(--eq-surface-2);
      }

      tbody tr {
        transition: background-color 0.16s ease;
      }

      tbody tr:hover {
        background: var(--eq-field);
      }

      tr:last-child td {
        border-bottom: 0;
      }

      .is-rank {
        width: 36px;
        color: var(--eq-teal);
        font-family: var(--eq-mono);
        font-size: 10.5px;
        font-variant-numeric: tabular-nums;
      }

      .is-code {
        color: var(--eq-muted);
        font-family: var(--eq-mono);
        font-size: 11px;
        font-variant-numeric: tabular-nums;
      }

      .is-name {
        max-width: 220px;
        overflow: hidden;
        text-overflow: ellipsis;
        color: var(--eq-text);
        font-weight: 550;
      }

      .is-num {
        text-align: right;
        font-variant-numeric: tabular-nums;
      }

      .is-util {
        width: 220px;
      }
    }

    &__util {
      display: flex;
      align-items: center;
      gap: 10px;

      &-bar {
        flex: 1;
        height: 5px;
        border-radius: 1px;
        background: var(--eq-line-soft);
        overflow: hidden;

        i {
          display: block;
          height: 100%;
          border-radius: 1px;
          background: #2c7c73;
        }
      }

      &-value {
        width: 44px;
        text-align: right;
        font-family: var(--eq-num);
        font-variant-numeric: tabular-nums;
        color: var(--eq-ink);
      }
    }

    &__rank-list {
      display: flex;
      flex-direction: column;
      gap: 3px;
    }

    &__rank-item {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 7px 0;
      font-size: 12.5px;
    }

    &__rank {
      flex: none;
      width: 22px;
      height: 22px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      border-radius: 3px;
      border: 1px solid var(--eq-line);
      background: var(--eq-field);
      color: var(--eq-teal);
      font-family: var(--eq-mono);
      font-size: 10px;
      font-variant-numeric: tabular-nums;
    }

    &__rank-name {
      flex: none;
      width: 150px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      color: var(--eq-ink);
    }

    &__rank-bar {
      flex: 1;
      height: 5px;
      border-radius: 1px;
      background: var(--eq-line-soft);
      overflow: hidden;

      i {
        display: block;
        height: 100%;
        border-radius: 1px;
        background: #2c7c73;
      }
    }

    &__rank-value {
      flex: none;
      width: 84px;
      text-align: right;
      font-family: var(--eq-mono);
      font-size: 10.5px;
      color: var(--eq-muted);
      font-variant-numeric: tabular-nums;
    }

    &__empty {
      padding: 32px 0;
      text-align: center;
      color: var(--eq-muted);
      font-size: 12px;
    }

    &__foot {
      margin-top: 14px;
      padding: 12px 16px;
      border: 1px solid var(--eq-line);
      border-radius: 6px;
      background: var(--eq-surface);
      font-size: 11.5px;
      color: var(--eq-muted);

      /* 页脚底部留白已由 .eq-report 的 padding 控制 */
      animation: eq-fade-in 0.5s ease 0.45s backwards;
    }

    /* ---------- v1.6 台面动效：读数滚动、利用率条生长扫光、行入场 ---------- */
    &__kpi {
      animation: eq-rise-in 0.55s var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 46ms + 130ms);
    }

    &__panel {
      animation: eq-rise-in 0.55s var(--eq-ease-out) 0.22s backwards;
    }

    &__grid &__panel {
      animation-delay: 0.3s;
    }

    &__table tbody tr {
      animation: eq-fade-in 0.42s ease backwards;
      animation-delay: calc(var(--i, 0) * 26ms + 180ms);
    }

    &__util-bar i {
      position: relative;
      overflow: hidden;
      transform-origin: 0 50%;
      animation: eq-bar-grow-x 0.82s var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 28ms + 240ms);

      &::after {
        content: '';
        position: absolute;
        top: 0;
        bottom: 0;
        left: 0;
        width: 50%;
        background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.55), transparent);
        transform: translateX(-130%);
        animation: eq-sheen-x 3.6s var(--eq-ease-io) infinite;
        animation-delay: calc(var(--i, 0) * 180ms + 1.5s);
      }
    }

    &__rank-item {
      animation: eq-rise-in 0.45s var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 44ms + 320ms);
    }

    &__rank-bar i {
      position: relative;
      overflow: hidden;
      transform-origin: 0 50%;
      animation: eq-bar-grow-x 0.8s var(--eq-ease-out) backwards;
      animation-delay: calc(var(--i, 0) * 44ms + 420ms);

      &::after {
        content: '';
        position: absolute;
        top: 0;
        bottom: 0;
        left: 0;
        width: 50%;
        background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.55), transparent);
        transform: translateX(-130%);
        animation: eq-sheen-x 3.6s var(--eq-ease-io) infinite;
        animation-delay: calc(var(--i, 0) * 180ms + 1.7s);
      }
    }
  }

  @media (max-width: 1280px) {
    .eq-report__kpis {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }

    .eq-report__kpi {
      border-top: 1px solid var(--eq-line-soft);
    }

    .eq-report__kpi:nth-child(3n + 1) {
      border-left: 0;
    }

    .eq-report__kpi:nth-child(-n + 3) {
      border-top: 0;
    }
  }

  @media (max-width: 960px) {
    .eq-report__grid {
      grid-template-columns: minmax(0, 1fr);
    }

    .eq-report__kpis {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .eq-report__kpi:nth-child(n) {
      border-left: 1px solid var(--eq-line-soft);
      border-top: 1px solid var(--eq-line-soft);
    }

    .eq-report__kpi:nth-child(2n + 1) {
      border-left: 0;
    }

    .eq-report__kpi:nth-child(-n + 2) {
      border-top: 0;
    }
  }
</style>
