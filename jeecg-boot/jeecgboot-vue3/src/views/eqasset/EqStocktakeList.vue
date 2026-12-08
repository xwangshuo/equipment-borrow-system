<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">资产盘点</h1>
        <p class="eq-page-head__sub">按全部/位置/分类生成盘点清单，盘盈盘亏完成后自动同步台账</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqstocktake:eq_stocktake:add'" type="primary" class="eq-page-head__primary" @click="handleAdd">新建盘点</a-button>
      </div>
    </section>

    <BasicTable @register="registerTable">
      <template #action="{ record }">
        <TableAction :actions="getTableAction(record)" />
      </template>
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'progress'">
          <span class="eq-num">{{ record.checkedCount || 0 }}</span>
          <span style="color: var(--eq-muted)"> / {{ record.totalCount || 0 }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'status'">
          <span class="eq-status" :class="record.status === '1' ? 'eq-status--green' : 'eq-status--blue'">
            <i class="eq-status__dot"></i>{{ record.status === '1' ? '已完成' : '进行中' }}
          </span>
        </template>
      </template>
    </BasicTable>

    <a-modal v-model:open="modalOpen" title="新建盘点任务" :confirm-loading="saving" width="560px" @ok="handleSubmit">
      <a-form :model="form" :label-col="{ span: 5 }" :wrapper-col="{ span: 18 }">
        <a-form-item label="盘点名称" required><a-input v-model:value="form.stocktakeName" placeholder="如 2026 年秋季学期资产盘点" /></a-form-item>
        <a-form-item label="盘点范围">
          <a-select v-model:value="form.scope" :options="scopeOptions" @change="onScopeChange" />
        </a-form-item>
        <a-form-item v-if="form.scope !== '1'" label="范围取值" required>
          <a-input v-model:value="form.scopeValue" :placeholder="form.scope === '3' ? '如 实验楼 A301' : '如 计算机类'" />
        </a-form-item>
        <a-form-item label="计划日期">
          <a-date-picker v-model:value="form.planDate" value-format="YYYY-MM-DD" style="width: 100%" />
        </a-form-item>
        <a-form-item label="备注"><a-textarea v-model:value="form.remark" :rows="2" /></a-form-item>
      </a-form>
    </a-modal>

    <a-drawer v-model:open="drawerOpen" :title="`盘点明细 · ${currentTask.stocktakeNo || ''}`" width="900" placement="right">
      <div class="eq-stocktake-sum">
        <span>{{ currentTask.stocktakeName }}</span>
        <span>已盘 <b>{{ items.filter((i) => i.result !== '0').length }}</b> / {{ items.length }}</span>
        <span>盘盈 <b class="eq-stocktake-sum--profit">{{ items.filter((i) => i.result === '2').length }}</b></span>
        <span>盘亏 <b class="eq-stocktake-sum--loss">{{ items.filter((i) => i.result === '3').length }}</b></span>
        <a-button v-if="currentTask.status === '0'" type="primary" size="small" :loading="finishing" @click="doFinish">完成盘点</a-button>
      </div>
      <a-table :data-source="items" :columns="itemColumns" row-key="id" size="small" :pagination="false" :scroll="{ y: 460 }">
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'actualNum'">
            <a-input-number
              v-model:value="record.actualNum"
              :min="0"
              size="small"
              :disabled="currentTask.status === '1'"
              style="width: 90px"
              @change="(val) => onActualChange(record, val)"
            />
          </template>
          <template v-else-if="column.dataIndex === 'result'">
            <a-tag v-if="record.result === '1'" color="green">正常</a-tag>
            <a-tag v-else-if="record.result === '2'" color="blue">盘盈 +{{ record.diffNum }}</a-tag>
            <a-tag v-else-if="record.result === '3'" color="red">盘亏 {{ record.diffNum }}</a-tag>
            <a-tag v-else>未盘</a-tag>
          </template>
          <template v-else-if="column.dataIndex === 'action'">
            <a-button v-if="currentTask.status === '0'" type="link" size="small" @click="saveItem(record)">保存</a-button>
          </template>
        </template>
      </a-table>
    </a-drawer>
  </div>
</template>

<script lang="ts" name="eqasset-eqStocktake" setup>
  import { ref, reactive } from 'vue';
  import { BasicTable, useTable, TableAction } from '/@/components/Table';
  import { useListPage } from '/@/hooks/system/useListPage';
  import { useMessage } from '/@/hooks/web/useMessage';
  import { defHttp } from '/@/utils/http/axios';

  const { createMessage, createConfirm } = useMessage();
  const columns = [
    { title: '盘点单号', align: 'left', dataIndex: 'stocktakeNo', width: 170 },
    { title: '盘点名称', align: 'left', dataIndex: 'stocktakeName', width: 220 },
    {
      title: '范围',
      align: 'left',
      dataIndex: 'scope',
      width: 170,
      customRender: ({ record }) => `${record.scope === '1' ? '全部资产' : record.scope === '2' ? '按分类' : '按位置'}${record.scopeValue ? ' · ' + record.scopeValue : ''}`,
    },
    { title: '计划日期', align: 'center', dataIndex: 'planDate', width: 110, customRender: ({ text }) => (text ? String(text).substring(0, 10) : '-') },
    { title: '进度', align: 'center', dataIndex: 'progress', width: 100 },
    { title: '盘盈', align: 'center', dataIndex: 'profitCount', width: 70 },
    { title: '盘亏', align: 'center', dataIndex: 'lossCount', width: 70 },
    { title: '状态', align: 'center', dataIndex: 'status', width: 100 },
    { title: '盘点人', align: 'center', dataIndex: 'operator', width: 90 },
  ];

  const queryParam = reactive<any>({});
  const { tableContext } = useListPage({
    tableProps: {
      title: '盘点任务',
      api: (params) => defHttp.get({ url: '/eqstocktake/eqStocktake/list', params }),
      columns,
      canResize: true,
      formConfig: {
        schemas: [{ label: '盘点名称', field: 'stocktakeName', component: 'Input', colProps: { span: 8 } }] as any,
        autoSubmitOnEnter: true,
      },
      actionColumn: { width: 170, fixed: 'right' },
      beforeFetch: (params) => Object.assign(params, queryParam),
    },
  });
  const [registerTable, { reload }] = tableContext;

  const scopeOptions = [
    { label: '全部资产', value: '1' },
    { label: '按位置', value: '3' },
    { label: '按分类', value: '2' },
  ];
  const modalOpen = ref(false);
  const saving = ref(false);
  const form = reactive<any>({ stocktakeName: '', scope: '1', scopeValue: '', planDate: '', remark: '' });
  function handleAdd() {
    Object.assign(form, { stocktakeName: '', scope: '1', scopeValue: '', planDate: '', remark: '' });
    modalOpen.value = true;
  }
  function onScopeChange() {
    form.scopeValue = '';
  }
  async function handleSubmit() {
    if (!form.stocktakeName) {
      createMessage.warning('请填写盘点名称');
      return;
    }
    saving.value = true;
    try {
      const res: any = await defHttp.post({ url: '/eqstocktake/eqStocktake/add', params: { ...form } });
      createMessage.success(res?.message || '盘点任务已创建');
      modalOpen.value = false;
      reload();
    } finally {
      saving.value = false;
    }
  }

  const drawerOpen = ref(false);
  const finishing = ref(false);
  const currentTask = ref<any>({});
  const items = ref<any[]>([]);
  const itemColumns = [
    { title: '设备名称', dataIndex: 'equipmentName', width: 180 },
    { title: '位置', dataIndex: 'location', width: 150 },
    { title: '账面', dataIndex: 'bookNum', width: 70, align: 'center' },
    { title: '实盘', dataIndex: 'actualNum', width: 110, align: 'center' },
    { title: '差异', dataIndex: 'diffNum', width: 70, align: 'center' },
    { title: '结果', dataIndex: 'result', width: 100, align: 'center' },
    { title: '操作', dataIndex: 'action', width: 80, align: 'center' },
  ];

  function openDrawer(record) {
    currentTask.value = record;
    drawerOpen.value = true;
    items.value = [];
    loadItems(record.id);
  }
  function loadItems(stocktakeId) {
    defHttp.get({ url: '/eqstocktake/eqStocktake/itemList', params: { stocktakeId } }).then((res: any) => {
      items.value = (res || []).map((item) => ({ ...item, actualNum: item.actualNum ?? undefined }));
    });
  }
  async function saveItem(record) {
    if (record.actualNum === undefined || record.actualNum === null) {
      createMessage.warning('请先填写实盘数量');
      return;
    }
    await defHttp.post({ url: '/eqstocktake/eqStocktake/record', params: { itemId: record.id, actualNum: record.actualNum, remark: record.remark } });
    createMessage.success('已保存');
    loadItems(currentTask.value.id);
  }
  function onActualChange(record, val) {
    record.diffNum = (val || 0) - (record.bookNum || 0);
  }
  function doFinish() {
    createConfirm({
      iconType: 'warning',
      title: '完成盘点',
      content: '完成后将按差异同步资产台账，且不可再修改。',
      onOk: () => {
        finishing.value = true;
        return defHttp
          .post({ url: '/eqstocktake/eqStocktake/finish', params: { id: currentTask.value.id } })
          .then(() => {
            createMessage.success('盘点已完成');
            drawerOpen.value = false;
            reload();
          })
          .finally(() => {
            finishing.value = false;
          });
      },
    });
  }

  function getTableAction(record) {
    const actions: any[] = [{ label: '盘点', onClick: openDrawer.bind(null, record) }];
    if (record.status === '0') {
      actions.push({
        label: '删除',
        color: 'error',
        popConfirm: {
          title: '确认删除该盘点任务？',
          confirm: () =>
            defHttp.delete({ url: '/eqstocktake/eqStocktake/delete', params: { id: record.id } }, { joinParamsToUrl: true }).then(() => reload()),
        },
        auth: 'eqstocktake:eq_stocktake:delete',
      });
    }
    return actions;
  }
</script>

<style lang="less" scoped>
  .eq-stocktake-sum {
    display: flex;
    align-items: center;
    gap: 16px;
    margin-bottom: 12px;
    color: var(--eq-secondary);
    font-size: 13px;
  }
  .eq-stocktake-sum--profit {
    color: var(--eq-status-blue);
  }
  .eq-stocktake-sum--loss {
    color: var(--eq-status-red);
  }
</style>
