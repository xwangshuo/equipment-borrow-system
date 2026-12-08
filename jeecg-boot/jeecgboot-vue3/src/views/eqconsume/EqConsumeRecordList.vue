<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">耗材领用</h1>
        <p class="eq-page-head__sub">提交领用 → 库房发放扣库存 → 结余退回回补库存</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqconsume:eq_consume_record:add'" type="primary" class="eq-page-head__primary" @click="handleAdd">提交领用</a-button>
      </div>
    </section>

    <section class="eq-capsules">
      <button
        v-for="c in capsules"
        :key="c.key"
        type="button"
        class="eq-capsule"
        :class="{ 'eq-capsule--active': activeStatus === c.key }"
        @click="onFilter(c.key)"
      >
        {{ c.label }} <span class="eq-capsule__count">{{ counts[c.key] || 0 }}</span>
      </button>
      <a class="eq-capsules__clear" @click="onFilter('')">清除筛选</a>
    </section>

    <BasicTable @register="registerTable">
      <template #action="{ record }">
        <TableAction :actions="getTableAction(record)" />
      </template>
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'num'">
          <span class="eq-num">{{ record.num }}</span>
          <span style="color: var(--eq-muted)"> {{ record.unit || '' }}</span>
        </template>
        <template v-else-if="column.dataIndex === 'status'">
          <span class="eq-status" :class="'eq-status--' + STATUS_STYLE[record.status]">
            <i class="eq-status__dot"></i>{{ STATUS_TEXT[record.status] }}
          </span>
        </template>
      </template>
    </BasicTable>

    <a-modal v-model:open="modalOpen" title="提交领用申请" :confirm-loading="saving" width="560px" @ok="handleSubmit">
      <a-form :model="form" :label-col="{ span: 5 }" :wrapper-col="{ span: 18 }">
        <a-form-item label="耗材" required>
          <a-select
            v-model:value="form.consumableId"
            show-search
            option-filter-prop="label"
            :options="consumableOptions"
            placeholder="选择有库存的耗材"
            @change="onConsumableChange"
          />
        </a-form-item>
        <a-form-item label="领用数量" required>
          <a-input-number v-model:value="form.num" :min="1" :max="form.stock || 999" style="width: 100%" />
          <span v-if="form.stock" class="eq-modal-note" style="margin-left: 8px">可用 {{ form.stock }} {{ form.unit }}</span>
        </a-form-item>
        <a-form-item label="用途说明" required>
          <a-textarea v-model:value="form.purpose" :rows="3" :maxlength="500" show-count placeholder="如：综合布线实验、课程材料打印" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="rejectOpen" title="驳回领用" :confirm-loading="saving" ok-text="确认驳回" cancel-text="取消" @ok="doReject">
      <p class="eq-modal-note">{{ rejectForm.recordNo }}　{{ rejectForm.consumableName }}</p>
      <a-textarea v-model:value="rejectForm.remark" :rows="3" :maxlength="200" placeholder="驳回原因" />
    </a-modal>
  </div>
</template>

<script lang="ts" name="eqconsume-eqConsumeRecord" setup>
  import { ref, reactive, onMounted } from 'vue';
  import { BasicTable, useTable, TableAction } from '/@/components/Table';
  import { useListPage } from '/@/hooks/system/useListPage';
  import { useMessage } from '/@/hooks/web/useMessage';
  import { defHttp } from '/@/utils/http/axios';

  const STATUS_TEXT: Record<string, string> = { '0': '待发放', '1': '已发放', '2': '已驳回', '3': '已退回' };
  const STATUS_STYLE: Record<string, string> = { '0': 'orange', '1': 'green', '2': 'red', '3': 'gray' };
  const capsules = [
    { key: '', label: '全部' },
    { key: '0', label: '待发放' },
    { key: '1', label: '已发放' },
    { key: '2', label: '已驳回' },
    { key: '3', label: '已退回' },
  ];

  const { createMessage, createConfirm } = useMessage();
  const columns = [
    { title: '领用单号', align: 'left', dataIndex: 'recordNo', width: 170 },
    { title: '耗材名称', align: 'left', dataIndex: 'consumableName', width: 180 },
    { title: '数量', align: 'right', dataIndex: 'num', width: 100 },
    { title: '领用人', align: 'center', dataIndex: 'applicantName', width: 100 },
    { title: '用途', align: 'left', dataIndex: 'purpose', ellipsis: true },
    { title: '状态', align: 'center', dataIndex: 'status', width: 100 },
    { title: '发放人', align: 'center', dataIndex: 'issuer', width: 100 },
    { title: '发放时间', align: 'center', dataIndex: 'issueTime', width: 150 },
  ];
  const searchFormSchema = [
    { label: '领用单号', field: 'recordNo', component: 'Input', colProps: { span: 8 } },
    { label: '耗材名称', field: 'consumableName', component: 'Input', colProps: { span: 8 } },
  ];

  const activeStatus = ref('');
  const counts = ref<Record<string, number>>({});
  const queryParam = reactive<any>({});

  const { tableContext } = useListPage({
    tableProps: {
      title: '耗材领用记录',
      api: (params) => defHttp.get({ url: '/eqconsume/eqConsumeRecord/list', params }),
      columns,
      canResize: true,
      formConfig: { schemas: searchFormSchema as any, autoSubmitOnEnter: true },
      actionColumn: { width: 170, fixed: 'right' },
      beforeFetch: (params) => {
        if (activeStatus.value) params.status = activeStatus.value;
        return Object.assign(params, queryParam);
      },
    },
  });
  const [registerTable, { reload }] = tableContext;

  function loadCounts() {
    defHttp.get({ url: '/eqconsume/eqConsumeRecord/statusCount' }).then((res: any) => {
      counts.value = res || {};
    });
  }
  onMounted(loadCounts);

  function onFilter(key: string) {
    activeStatus.value = key;
    reload();
  }

  const modalOpen = ref(false);
  const saving = ref(false);
  const consumableOptions = ref<any[]>([]);
  const form = reactive<any>({ consumableId: undefined, num: 1, purpose: '', stock: 0, unit: '' });
  function loadConsumables() {
    defHttp.get({ url: '/eqconsumable/eqConsumable/availableList' }).then((res: any) => {
      consumableOptions.value = (res || []).map((item) => ({
        label: `${item.consumableName}（可用 ${item.availableNum} ${item.unit || ''}）`,
        value: item.id,
        stock: item.availableNum,
        unit: item.unit,
      }));
    });
  }
  function handleAdd() {
    loadConsumables();
    Object.assign(form, { consumableId: undefined, num: 1, purpose: '', stock: 0, unit: '' });
    modalOpen.value = true;
  }
  function onConsumableChange(value) {
    const item = consumableOptions.value.find((i) => i.value === value);
    form.stock = item?.stock || 0;
    form.unit = item?.unit || '';
    form.num = 1;
  }
  async function handleSubmit() {
    if (!form.consumableId) {
      createMessage.warning('请选择耗材');
      return;
    }
    if (!form.purpose || !form.purpose.trim()) {
      createMessage.warning('请填写用途说明');
      return;
    }
    saving.value = true;
    try {
      await defHttp.post({ url: '/eqconsume/eqConsumeRecord/add', params: { consumableId: form.consumableId, num: form.num, purpose: form.purpose } });
      createMessage.success('领用申请已提交');
      modalOpen.value = false;
      reload();
      loadCounts();
    } finally {
      saving.value = false;
    }
  }

  const rejectOpen = ref(false);
  const rejectForm = reactive<any>({ id: '', recordNo: '', consumableName: '', remark: '' });
  function openReject(record) {
    Object.assign(rejectForm, { id: record.id, recordNo: record.recordNo, consumableName: record.consumableName, remark: '' });
    rejectOpen.value = true;
  }
  async function doReject() {
    saving.value = true;
    try {
      await defHttp.post({ url: '/eqconsume/eqConsumeRecord/reject', params: { id: rejectForm.id, remark: rejectForm.remark } });
      createMessage.success('已驳回');
      rejectOpen.value = false;
      reload();
      loadCounts();
    } finally {
      saving.value = false;
    }
  }

  function doAction(url: string, record, text: string, confirmTitle?: string) {
    const run = () =>
      defHttp.post({ url, params: { id: record.id } }).then(() => {
        createMessage.success(text);
        reload();
        loadCounts();
      });
    if (confirmTitle) {
      createConfirm({ iconType: 'warning', title: confirmTitle, content: `${record.recordNo}　${record.consumableName}`, onOk: run });
    } else {
      run();
    }
  }

  function getTableAction(record) {
    const actions: any[] = [];
    if (record.status === '0') {
      actions.push({ label: '发放', onClick: () => doAction('/eqconsume/eqConsumeRecord/issue', record, '已发放', '确认发放'), auth: 'eqconsume:eq_consume_record:issue' });
      actions.push({ label: '驳回', color: 'error', onClick: openReject.bind(null, record), auth: 'eqconsume:eq_consume_record:reject' });
    }
    if (record.status === '1') {
      actions.push({ label: '退回', onClick: () => doAction('/eqconsume/eqConsumeRecord/returnBack', record, '已退回', '确认退回并回补库存'), auth: 'eqconsume:eq_consume_record:returnBack' });
    }
    return actions;
  }
</script>
