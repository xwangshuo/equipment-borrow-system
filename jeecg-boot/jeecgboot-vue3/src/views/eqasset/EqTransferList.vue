<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">资产调拨</h1>
        <p class="eq-page-head__sub">跨实验室、跨院系调拨，审批通过后经办落位置变更</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqtransfer:eq_transfer:add'" type="primary" class="eq-page-head__primary" @click="handleAdd">发起调拨</a-button>
      </div>
    </section>

    <BasicTable @register="registerTable">
      <template #action="{ record }">
        <TableAction :actions="getTableAction(record)" />
      </template>
    </BasicTable>

    <a-modal v-model:open="modalOpen" title="发起资产调拨" :confirm-loading="saving" width="620px" @ok="handleSubmit">
      <a-form :model="form" :label-col="{ span: 5 }" :wrapper-col="{ span: 18 }">
        <a-form-item label="调拨设备" required>
          <a-select
            v-model:value="form.equipmentId"
            show-search
            option-filter-prop="label"
            :options="equipmentOptions"
            placeholder="选择设备"
            @change="onEquipmentChange"
          />
        </a-form-item>
        <a-form-item label="调拨数量" required>
          <a-input-number v-model:value="form.num" :min="1" :max="form.totalNum || 999" style="width: 100%" />
          <span v-if="form.totalNum" class="eq-modal-note" style="margin-left: 8px">总量 {{ form.totalNum }} 台，当前位置 {{ form.fromLocation }}</span>
        </a-form-item>
        <a-form-item label="调入位置" required><a-input v-model:value="form.toLocation" placeholder="如 实验楼 A305" /></a-form-item>
        <a-form-item label="调入部门"><a-input v-model:value="form.toDept" placeholder="如 信息学院" /></a-form-item>
        <a-form-item label="调拨原因" required><a-textarea v-model:value="form.reason" :rows="3" :maxlength="500" show-count /></a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script lang="ts" name="eqasset-eqTransfer" setup>
  import { ref, reactive } from 'vue';
  import { BasicTable, useTable, TableAction } from '/@/components/Table';
  import { useListPage } from '/@/hooks/system/useListPage';
  import { useMessage } from '/@/hooks/web/useMessage';
  import { defHttp } from '/@/utils/http/axios';

  const STATUS_TEXT: Record<string, string> = { '0': '待审批', '1': '已通过', '2': '已驳回', '3': '已完成' };
  const { createMessage, createConfirm } = useMessage();

  const columns = [
    { title: '调拨单号', align: 'left', dataIndex: 'transferNo', width: 170 },
    { title: '设备', align: 'left', dataIndex: 'equipmentName', width: 160 },
    { title: '数量', align: 'center', dataIndex: 'num', width: 70 },
    {
      title: '调拨路径',
      align: 'left',
      dataIndex: 'toLocation',
      width: 260,
      customRender: ({ record }) => `${record.fromLocation || '-'} → ${record.toLocation || '-'}`,
    },
    { title: '原因', align: 'left', dataIndex: 'reason', ellipsis: true },
    {
      title: '状态',
      align: 'center',
      dataIndex: 'status',
      width: 90,
      customRender: ({ text }) => STATUS_TEXT[text] || text,
    },
    { title: '审批人', align: 'center', dataIndex: 'approver', width: 90 },
    { title: '经办人', align: 'center', dataIndex: 'operator', width: 90 },
  ];

  const queryParam = reactive<any>({});
  const { tableContext } = useListPage({
    tableProps: {
      title: '资产调拨单',
      api: (params) => defHttp.get({ url: '/eqtransfer/eqTransfer/list', params }),
      columns,
      canResize: true,
      formConfig: {
        schemas: [
          { label: '调拨单号', field: 'transferNo', component: 'Input', colProps: { span: 8 } },
          { label: '设备名称', field: 'equipmentName', component: 'Input', colProps: { span: 8 } },
        ] as any,
        autoSubmitOnEnter: true,
      },
      actionColumn: { width: 190, fixed: 'right' },
      beforeFetch: (params) => Object.assign(params, queryParam),
    },
  });
  const [registerTable, { reload }] = tableContext;

  const modalOpen = ref(false);
  const saving = ref(false);
  const equipmentOptions = ref<any[]>([]);
  const form = reactive<any>({ equipmentId: undefined, num: 1, toLocation: '', toDept: '', reason: '', totalNum: 0, fromLocation: '' });

  function loadEquipments() {
    defHttp.get({ url: '/eqequipment/eqEquipment/list', params: { pageNo: 1, pageSize: 200 } }).then((res: any) => {
      equipmentOptions.value = (res?.records || []).map((eq) => ({
        label: `${eq.equipmentName}（${eq.location || '无位置'} · ${eq.totalNum} 台）`,
        value: eq.id,
        totalNum: eq.totalNum,
        location: eq.location,
      }));
    });
  }
  function handleAdd() {
    loadEquipments();
    Object.assign(form, { equipmentId: undefined, num: 1, toLocation: '', toDept: '', reason: '', totalNum: 0, fromLocation: '' });
    modalOpen.value = true;
  }
  function onEquipmentChange(value) {
    const eq = equipmentOptions.value.find((i) => i.value === value);
    form.totalNum = eq?.totalNum || 0;
    form.fromLocation = eq?.location || '';
  }
  async function handleSubmit() {
    if (!form.equipmentId || !form.toLocation || !form.reason) {
      createMessage.warning('请填写设备、调入位置与调拨原因');
      return;
    }
    saving.value = true;
    try {
      await defHttp.post({
        url: '/eqtransfer/eqTransfer/add',
        params: { equipmentId: form.equipmentId, num: form.num, toLocation: form.toLocation, toDept: form.toDept, reason: form.reason },
      });
      createMessage.success('调拨申请已提交');
      modalOpen.value = false;
      reload();
    } finally {
      saving.value = false;
    }
  }

  function doAction(url: string, record, text: string, confirmTitle: string, extra: any = {}) {
    createConfirm({
      iconType: 'warning',
      title: confirmTitle,
      content: `${record.transferNo}　${record.equipmentName}`,
      onOk: () =>
        defHttp.post({ url, params: { id: record.id, ...extra } }).then(() => {
          createMessage.success(text);
          reload();
        }),
    });
  }

  function getTableAction(record) {
    if (record.status === '0') {
      return [
        { label: '审批通过', onClick: () => doAction('/eqtransfer/eqTransfer/approve', record, '审批通过', '确认通过该调拨', { pass: true }), auth: 'eqtransfer:eq_transfer:approve' },
        { label: '驳回', color: 'error', onClick: () => doAction('/eqtransfer/eqTransfer/approve', record, '已驳回', '确认驳回该调拨', { pass: false }), auth: 'eqtransfer:eq_transfer:approve' },
      ];
    }
    if (record.status === '1') {
      return [{ label: '经办完成', onClick: () => doAction('/eqtransfer/eqTransfer/finish', record, '调拨完成', '确认已完成调拨并更新位置'), auth: 'eqtransfer:eq_transfer:finish' }];
    }
    return [];
  }
</script>
