<template>
  <div class="eq-apply-page">
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">场地预约</h1>
        <p class="eq-page-head__sub">
          共 {{ totalCount }} 条 · <template v-if="canApprove">待我审核 {{ statusCounts['0'] || 0 }} 条</template><template v-else>仅本人相关</template>
        </p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqbooking:eq_booking:exportXls'" @click="onExportXls">导出</a-button>
        <a-button type="primary" v-auth="'eqbooking:eq_booking:add'" class="eq-page-head__primary" @click="handleAdd">新建预约</a-button>
      </div>
    </section>

    <section class="eq-capsules">
      <button
        v-for="c in capsuleDefs"
        :key="c.key"
        type="button"
        class="eq-capsule"
        :class="{ 'eq-capsule--active': activeStatus === c.key, 'eq-capsule--danger': c.key === '6' || c.key === '2' }"
        @click="onFilter(c.key)"
      >
        {{ c.label }} <span class="eq-capsule__count">{{ statusCounts[c.key] || 0 }}</span>
      </button>
      <a class="eq-capsules__clear" @click="onClearFilter">清除筛选</a>
    </section>

    <BasicTable @register="registerTable" :rowSelection="rowSelection">
      <template #tableTitle>
        <j-upload-button v-auth="'eqbooking:eq_booking:importExcel'" preIcon="ant-design:import-outlined" @click="onImportXls">导入</j-upload-button>
        <a-dropdown v-if="selectedRowKeys.length > 0">
          <template #overlay>
            <a-menu>
              <a-menu-item key="1" @click="batchHandleDelete"><Icon icon="ant-design:delete-outlined"></Icon>删除</a-menu-item>
            </a-menu>
          </template>
          <a-button v-auth="'eqbooking:eq_booking:deleteBatch'">批量操作<Icon icon="mdi:chevron-down"></Icon></a-button>
        </a-dropdown>
        <super-query :config="superQueryConfig" @search="handleSuperQuery" />
      </template>
      <template #action="{ record }">
        <TableAction :actions="getTableAction(record)" :dropDownActions="getDropDownAction(record)" />
      </template>
    </BasicTable>

    <footer class="eq-page-footer">
      <span>待审核 → 已通过 → 使用中 → 已完成；驳回、取消、爽约为终态</span>
      <span>同一场地同一时段只允许一条有效预约 · 冲突自动拦截</span>
    </footer>

    <EqBookingModal @register="registerModal" @success="handleSuccess" />

    <!-- 审核弹窗 -->
    <a-modal v-model:open="approveVisible" :title="approveTitle" :confirm-loading="approveLoading" ok-text="确定" cancel-text="取消" @ok="doApprove">
      <p class="eq-modal-note">预约单：{{ approveForm.bookingNo }}　场地：{{ approveForm.roomName }}　时段：{{ approveForm.range }}</p>
      <a-textarea v-model:value="approveForm.remark" :rows="3" :maxlength="200" placeholder="审核意见，驳回时请写明原因" />
    </a-modal>

    <!-- 场地日程 -->
    <a-modal v-model:open="planVisible" title="场地日程" :footer="null" width="620px">
      <p class="eq-modal-note">{{ planForm.roomName }}　{{ planForm.date }}</p>
      <a-spin :spinning="planLoading">
        <a-empty v-if="!planLoading && planList.length === 0" description="当天没有有效预约" />
        <div v-for="item in planList" :key="item.id" class="eq-plan-item">
          <span class="eq-plan-item__time">{{ timeOf(item.startTime) }} - {{ timeOf(item.endTime) }}</span>
          <span class="eq-plan-item__status" :class="'eq-plan-item__status--' + item.status">{{ BOOKING_STATUS[item.status] }}</span>
          <span class="eq-plan-item__name">{{ item.applicantName }}　{{ item.purpose || '' }}</span>
        </div>
      </a-spin>
    </a-modal>
  </div>
</template>

<script lang="ts" name="eqbooking-eqBooking" setup>
  import { ref, reactive, computed, onMounted } from 'vue';
  import { BasicTable, useTable, TableAction } from '/@/components/Table';
  import { useModal } from '/@/components/Modal';
  import { useListPage } from '/@/hooks/system/useListPage';
  import { usePermission } from '/@/hooks/web/usePermission';
  import { useMessage } from '/@/hooks/web/useMessage';
  import EqBookingModal from './components/EqBookingModal.vue';
  import { columns, searchFormSchema, superQuerySchema, BOOKING_STATUS } from './EqBooking.data';
  import { list, deleteOne, batchDelete, getImportUrl, getExportUrl, getStatusCounts, approveBooking, checkinBooking, finishBooking, cancelBooking, getDayPlan } from './EqBooking.api';

  const queryParam = reactive<any>({});
  const { createMessage, createConfirm } = useMessage();
  const { hasPermission } = usePermission();
  const canApprove = computed(() => hasPermission('eqbooking:eq_booking:approve'));

  const statusCounts = ref<Record<string, number>>({});
  const activeStatus = ref<string>('');
  const totalCount = computed(() => Object.values(statusCounts.value).reduce((a, b) => a + (b || 0), 0));
  const capsuleDefs = [
    { key: '', label: '全部' },
    { key: '0', label: '待审核' },
    { key: '1', label: '已通过' },
    { key: '3', label: '使用中' },
    { key: '4', label: '已完成' },
    { key: '2', label: '已驳回' },
    { key: '5', label: '已取消' },
    { key: '6', label: '已爽约' },
  ];

  const [registerModal, { openModal }] = useModal();
  const { tableContext, onExportXls, onImportXls } = useListPage({
    tableProps: {
      title: '场地预约',
      api: list,
      columns,
      canResize: true,
      formConfig: { schemas: searchFormSchema, autoSubmitOnEnter: true, showAdvancedButton: true },
      actionColumn: { width: 190, fixed: 'right' },
      beforeFetch: (params) => {
        if (activeStatus.value) {
          params.status = activeStatus.value;
        }
        return Object.assign(params, queryParam);
      },
    },
    exportConfig: { name: 'eq_booking', url: getExportUrl, params: queryParam },
    importConfig: { url: getImportUrl, success: handleSuccess },
  });

  const [registerTable, { reload }, { rowSelection, selectedRowKeys }] = tableContext;
  const superQueryConfig = reactive(superQuerySchema);

  let superQueryKeys: string[] = [];
  function handleSuperQuery(params) {
    superQueryKeys.forEach((k) => delete queryParam[k]);
    const next = params || {};
    superQueryKeys = Object.keys(next);
    superQueryKeys.forEach((k) => {
      queryParam[k] = next[k];
    });
    reload();
  }

  function loadCounts() {
    getStatusCounts().then((res) => {
      statusCounts.value = res || {};
    });
  }
  onMounted(loadCounts);

  function onFilter(key: string) {
    activeStatus.value = key;
    reload();
  }
  function onClearFilter() {
    activeStatus.value = '';
    reload();
  }

  function handleAdd() {
    openModal(true, { isUpdate: false, showFooter: true });
  }
  function handleDetail(record: Recordable) {
    openModal(true, { record, isUpdate: true, showFooter: false });
  }
  async function handleDelete(record) {
    await deleteOne({ id: record.id }, handleSuccess);
  }
  async function batchHandleDelete() {
    await batchDelete({ ids: selectedRowKeys.value }, handleSuccess);
  }
  function handleSuccess() {
    selectedRowKeys.value = [];
    reload();
    loadCounts();
  }

  // 审核
  const approveVisible = ref(false);
  const approveLoading = ref(false);
  const approveForm = reactive<any>({ id: '', bookingNo: '', roomName: '', range: '', pass: true, remark: '' });
  const approveTitle = computed(() => (approveForm.pass ? '审核通过' : '驳回预约'));
  function openApprove(record, pass: boolean) {
    Object.assign(approveForm, {
      id: record.id,
      bookingNo: record.bookingNo,
      roomName: record.roomName,
      range: `${timeOf(record.startTime)} - ${timeOf(record.endTime)}`,
      pass,
      remark: '',
    });
    approveVisible.value = true;
  }
  async function doApprove() {
    approveLoading.value = true;
    try {
      await approveBooking({ id: approveForm.id, pass: approveForm.pass, remark: approveForm.remark });
      createMessage.success(approveForm.pass ? '审核通过' : '已驳回');
      approveVisible.value = false;
      handleSuccess();
    } finally {
      approveLoading.value = false;
    }
  }

  function doAction(fn, params, successText: string) {
    fn(params).then(() => {
      createMessage.success(successText);
      handleSuccess();
    });
  }
  function doCancel(record) {
    createConfirm({
      iconType: 'warning',
      title: '取消预约',
      content: `确认取消 ${record.bookingNo}？`,
      onOk: () => doAction(cancelBooking, { id: record.id }, '预约已取消'),
    });
  }

  // 场地日程
  const planVisible = ref(false);
  const planLoading = ref(false);
  const planList = ref<any[]>([]);
  const planForm = reactive({ roomId: '', roomName: '', date: '' });
  function openPlan(record) {
    planForm.roomId = record.roomId;
    planForm.roomName = record.roomName;
    planForm.date = record.bookingDate ? String(record.bookingDate).substring(0, 10) : '';
    planVisible.value = true;
    planLoading.value = true;
    planList.value = [];
    getDayPlan({ roomId: planForm.roomId, date: planForm.date })
      .then((res) => {
        planList.value = res || [];
      })
      .finally(() => {
        planLoading.value = false;
      });
  }

  function timeOf(value) {
    return value ? String(value).substring(11, 16) : '';
  }

  function getTableAction(record) {
    const actions: any[] = [];
    if (record.status === '0' && hasPermission('eqbooking:eq_booking:approve')) {
      actions.push({ label: '审核', onClick: openApprove.bind(null, record, true), auth: 'eqbooking:eq_booking:approve' });
      actions.push({ label: '驳回', color: 'error', onClick: openApprove.bind(null, record, false), auth: 'eqbooking:eq_booking:approve' });
    }
    if (record.status === '1' && hasPermission('eqbooking:eq_booking:checkin')) {
      actions.push({ label: '签到', onClick: () => doAction(checkinBooking, { id: record.id }, '签到成功'), auth: 'eqbooking:eq_booking:checkin' });
    }
    if (record.status === '3' && hasPermission('eqbooking:eq_booking:finish')) {
      actions.push({ label: '结束', onClick: () => doAction(finishBooking, { id: record.id }, '已结束使用'), auth: 'eqbooking:eq_booking:finish' });
    }
    if ((record.status === '0' || record.status === '1') && hasPermission('eqbooking:eq_booking:cancel')) {
      actions.push({ label: '取消', color: 'error', onClick: doCancel.bind(null, record), auth: 'eqbooking:eq_booking:cancel' });
    }
    return actions;
  }
  function getDropDownAction(record) {
    const actions: any[] = [{ label: '日程', onClick: openPlan.bind(null, record) }, { label: '详情', onClick: handleDetail.bind(null, record) }];
    if (['2', '5', '6'].includes(record.status)) {
      actions.push({
        label: '删除',
        popConfirm: { title: '是否确认删除', confirm: handleDelete.bind(null, record), placement: 'topLeft' },
        auth: 'eqbooking:eq_booking:delete',
      });
    }
    return actions;
  }
</script>

<style lang="less" scoped>
  .eq-plan-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 0;
    border-bottom: 1px solid var(--eq-line-soft);
    font-size: 13px;
  }
  .eq-plan-item__time {
    min-width: 110px;
    font-variant-numeric: tabular-nums;
    color: var(--eq-text);
  }
  .eq-plan-item__status {
    min-width: 56px;
    color: var(--eq-muted);
    font-size: 12px;
  }
  .eq-plan-item__status--3 {
    color: var(--eq-status-blue);
  }
  .eq-plan-item__status--1 {
    color: var(--eq-status-green);
  }
  .eq-plan-item__name {
    color: var(--eq-secondary);
  }
</style>
