<template>
  <div class="eq-report">
    <header class="eq-report__head">
      <div class="eq-report__head-copy">
        <h1 class="eq-report__title">统计报表</h1>
        <p class="eq-report__sub">设备利用率 · 借用 TOP10 · 维修费用 · 数据截至 {{ updatedAt }}</p>
      </div>
      <div class="eq-report__actions">
        <a-button size="small" :loading="loading" @click="load">刷新</a-button>
        <a-button v-auth="'eqreport:eq_report:export'" type="primary" size="small" :loading="exporting" @click="onExport">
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
        <div v-for="k in kpis" :key="k.label" class="eq-report__kpi">
          <span class="eq-report__kpi-label">{{ k.label }}</span>
          <span class="eq-report__kpi-value" :class="k.tone ? `is-${k.tone}` : ''">{{ k.value }}</span>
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
              <tr v-for="(item, index) in report.utilization" :key="item.code || item.name">
                <td class="is-rank">{{ index + 1 }}</td>
                <td class="is-code">{{ item.code || '—' }}</td>
                <td class="is-name">{{ item.name }}</td>
                <td class="is-num">{{ item.totalNum }}</td>
                <td class="is-num">{{ item.borrowNum }}</td>
                <td class="is-util">
                  <div class="eq-report__util">
                    <span class="eq-report__util-bar"><i :style="{ width: barWidth(item.rate) }"></i></span>
                    <span class="eq-report__util-value">{{ item.rate }}%</span>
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
            <div v-for="(item, index) in report.borrowTop10" :key="item.name" class="eq-report__rank-item">
              <span class="eq-report__rank">{{ index + 1 }}</span>
              <span class="eq-report__rank-name" :title="item.name">{{ item.name }}</span>
              <span class="eq-report__rank-bar"><i :style="{ width: barWidth((item.cnt / maxBorrow) * 100) }"></i></span>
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
                <tr v-for="item in report.repairMonthly" :key="item.month">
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
      { label: '设备总量', value: num(s.equipmentTotal), hint: `${num(s.equipmentCount)} 类在用设备` },
      { label: '本年借用申请', value: num(s.yearApplyCount), hint: '按申请单统计' },
      { label: '当前在借', value: num(s.onLoanCount), hint: '状态为已借出' },
      { label: '超期未还', value: num(s.overdueCount), hint: '需催还', tone: Number(s.overdueCount) > 0 ? 'danger' : '' },
      { label: '场地爽约', value: num(s.noShowCount), hint: `已通过未签到 ${num(s.bookingApprovedCount)} 条` },
      { label: '本年维修费用', value: `¥${money(s.yearRepairCost)}`, hint: '按维修完成日期归集' },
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
    padding: 20px 24px 28px;

    &__head {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: 16px;
      margin-bottom: 18px;
    }

    &__title {
      margin: 0;
      font-size: 20px;
      font-weight: 600;
      color: var(--eq-ink);
      letter-spacing: 0.2px;
    }

    &__sub {
      margin: 6px 0 0;
      font-size: 12px;
      color: var(--eq-muted);
    }

    &__actions {
      display: flex;
      gap: 8px;
      flex: none;
    }

    &__state {
      padding: 80px 0;
      text-align: center;
      color: var(--eq-muted);
      font-size: 13px;
    }

    &__kpis {
      display: grid;
      grid-template-columns: repeat(6, minmax(0, 1fr));
      gap: 12px;
      margin-bottom: 16px;
    }

    &__kpi {
      display: flex;
      flex-direction: column;
      gap: 4px;
      padding: 14px 16px;
      background: #fff;
      border: 1px solid var(--eq-line);
      border-radius: 8px;
    }

    &__kpi-label {
      font-size: 12px;
      color: var(--eq-muted);
    }

    &__kpi-value {
      font-size: 22px;
      font-weight: 600;
      color: var(--eq-ink);
      font-variant-numeric: tabular-nums;

      &.is-danger {
        color: var(--eq-status-red);
      }
    }

    &__kpi-hint {
      font-size: 11px;
      color: var(--eq-muted);
    }

    &__grid {
      display: grid;
      grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
      gap: 16px;
      margin-top: 16px;
    }

    &__panel {
      padding: 16px 18px 18px;
      background: #fff;
      border: 1px solid var(--eq-line);
      border-radius: 8px;
    }

    &__panel-head {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 12px;

      h3 {
        margin: 0;
        font-size: 14px;
        font-weight: 600;
        color: var(--eq-ink);
      }

      span {
        font-size: 11px;
        color: var(--eq-muted);
      }
    }

    &__table-wrap {
      overflow-x: auto;
    }

    &__table {
      width: 100%;
      border-collapse: collapse;
      font-size: 12px;
      color: var(--eq-secondary);

      th,
      td {
        padding: 9px 10px;
        border-bottom: 1px solid var(--eq-line-soft);
        text-align: left;
        white-space: nowrap;
      }

      th {
        font-weight: 500;
        color: var(--eq-muted);
        background: var(--eq-bg);
      }

      tr:last-child td {
        border-bottom: 0;
      }

      .is-rank {
        width: 36px;
        color: var(--eq-muted);
        font-variant-numeric: tabular-nums;
      }

      .is-code {
        color: var(--eq-muted);
        font-variant-numeric: tabular-nums;
      }

      .is-name {
        max-width: 220px;
        overflow: hidden;
        text-overflow: ellipsis;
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
        height: 6px;
        border-radius: 999px;
        background: var(--eq-line-soft);
        overflow: hidden;

        i {
          display: block;
          height: 100%;
          border-radius: inherit;
          background: var(--eq-brand);
        }
      }

      &-value {
        width: 44px;
        text-align: right;
        font-variant-numeric: tabular-nums;
        color: var(--eq-ink);
      }
    }

    &__rank-list {
      display: flex;
      flex-direction: column;
      gap: 4px;
    }

    &__rank-item {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 6px 0;
      font-size: 12px;
    }

    &__rank {
      flex: none;
      width: 20px;
      height: 20px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      border-radius: 4px;
      background: var(--eq-bg);
      color: var(--eq-muted);
      font-size: 11px;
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
      height: 6px;
      border-radius: 999px;
      background: var(--eq-line-soft);
      overflow: hidden;

      i {
        display: block;
        height: 100%;
        border-radius: inherit;
        background: var(--eq-brand);
      }
    }

    &__rank-value {
      flex: none;
      width: 84px;
      text-align: right;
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
      margin-top: 16px;
      font-size: 11px;
      color: var(--eq-muted);
    }
  }

  @media (max-width: 1280px) {
    .eq-report__kpis {
      grid-template-columns: repeat(3, minmax(0, 1fr));
    }
  }

  @media (max-width: 960px) {
    .eq-report__grid {
      grid-template-columns: minmax(0, 1fr);
    }

    .eq-report__kpis {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }
</style>
