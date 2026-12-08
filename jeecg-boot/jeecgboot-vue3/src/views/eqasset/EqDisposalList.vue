<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">资产报废</h1>
        <p class="eq-page-head__sub">技术鉴定 → 批准 → 处置，处置后自动核减台账</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqdisposal:eq_disposal:add'" type="primary" class="eq-page-head__primary" @click="handleAdd">申请报废</a-button>
      </div>
    </section>

    <BasicTable @register="registerTable">
      <template #action="{ record }">
        <TableAction :actions="getTableAction(record)" />
      </template>
    </BasicTable>

    <a-modal v-model:open="modalOpen" title="申请资产报废" :confirm-loading="saving" width="620px" @ok="handleSubmit">
      <a-form :model="form" :label-col="{ span: 5 }" :wrapper-col="{ span: 18 }">
        <a-form-item label="报废设备" required>
          <a-select
            v-model:value="form.equipmentId"
            show-search
            option-filter-prop="label"
            :options="equipmentOptions"
            placeholder="选择设备"
            @change="onEquipmentChange"
          />
        </a-form-item>
        <a-form-item label="报废数量" required>
          <a-input-number v-model:value="form.num" :min="1" :max="form.totalNum || 999" style="width: 100%" />
          <span v-if="form.totalNum" class="eq-modal-note" style="margin-left: 8px">总量 {{ form.totalNum }} 台</span>
        </a-form-item>
        <a-form-item label="报废原因" required><a-textarea v-model:value="form.reason" :rows="3" :maxlength="500" show-count /></a-form-item>
        <a-form-item label="预估残值"><a-input-number v-model:value="form.residualValue" :min="0" :precision="2" style="width: 100%" /></a-form-item>
        <a-form-item label="处置方式">
          <a-select v-model:value="form.handleWay" :options="handleWays" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script lang="ts" name="eqasset-eqDisposal" setup>
  import { ref, reactive } from 'vue';
  import { BasicTable, useTable, TableAction } from '/@/components/Table';
  import { useListPage } from '/@/hooks/system/useListPage';
  import { useMessage } from '/@/hooks/web/useMessage';
  import { defHttp } from '/@/utils/http/axios';

  const STATUS_TEXT: Record<string, string> = { '0': '待鉴定', '1': '已批准', '2': '已驳回', '3': '已处置' };
  const HANDLE_WAY: Record<string, string> = { '1': '回收', '2': '转让', '3': '捐赠', '4': '留作教具' };
  const { createMessage, createConfirm } = useMessage();

  const columns = [
    { title: '报废单号', align: 'left', dataIndex: 'disposalNo', width: 170 },
    { title: '设备', align: 'left', dataIndex: 'equipmentName', width: 160 },
    { title: '数量', align: 'center', dataIndex: 'num', width: 70 },
    { title: '报废原因', align: 'left', dataIndex: 'reason', ellipsis: true },
    { title: '残值', align: 'right', dataIndex: 'residualValue', width: 90 },
    {
      title: '处置方式',
      align: 'center',
      dataIndex: 'handleWay',
      width: 100,
      customRender: ({ text }) => HANDLE_WAY[text] || text,
    },
    {
      title: '状态',
      align: 'center',
      dataIndex: 'status',
      width: 90,
      customRender: ({ text }) => STATUS_TEXT[text] || text,
    },
    { title: '鉴定人', align: 'center', dataIndex: 'appraiser', width: 90 },
  ];

  const queryParam = reactive<any>({});
  const { tableContext } = useListPage({
    tableProps: {
      title: '资产报废单',
      api: (params) => defHttp.get({ url: '/eqdisposal/eqDisposal/list', params }),
      columns,
      canResize: true,
      formConfig: {
        schemas: [
          { label: '报废单号', field: 'disposalNo', component: 'Input', colProps: { span: 8 } },
          { label: '设备名称', field: 'equipmentName', component: 'Input', colProps: { span: 8 } },
        ] as any,
        autoSubmitOnEnter: true,
      },
      actionColumn: { width: 190, fixed: 'right' },
      beforeFetch: (params) => Object.assign(params, queryParam),
    },
  });
  const [registerTable, { reload }] = tableContext;

  const handleWays = Object.entries(HANDLE_WAY).map(([value, label]) => ({ label, value }));
  const modalOpen = ref(false);
  const saving = ref(false);
  const equipmentOptions = ref<any[]>([]);
  const form = reactive<any>({ equipmentId: undefined, num: 1, reason: '', residualValue: 0, handleWay: '1', totalNum: 0 });

  function loadEquipments() {
    defHttp.get({ url: '/eqequipment/eqEquipment/list', params: { pageNo: 1, pageSize: 200 } }).then((res: any) => {
      equipmentOptions.value = (res?.records || []).map((eq) => ({
        label: `${eq.equipmentName}（${eq.location || '无位置'} · ${eq.totalNum} 台）`,
        value: eq.id,
        totalNum: eq.totalNum,
      }));
    });
  }
  function handleAdd() {
    loadEquipments();
    Object.assign(form, { equipmentId: undefined, num: 1, reason: '', residualValue: 0, handleWay: '1', totalNum: 0 });
    modalOpen.value = true;
  }
  function onEquipmentChange(value) {
    const eq = equipmentOptions.value.find((i) => i.value === value);
    form.totalNum = eq?.totalNum || 0;
    form.num = 1;
  }
  async function handleSubmit() {
    if (!form.equipmentId || !form.reason) {
      createMessage.warning('请选择设备并填写报废原因');
      return;
    }
    saving.value = true;
    try {
      await defHttp.post({
        url: '/eqdisposal/eqDisposal/add',
        params: { equipmentId: form.equipmentId, num: form.num, reason: form.reason, residualValue: form.residualValue, handleWay: form.handleWay },
      });
      createMessage.success('报废申请已提交');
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
      content: `${record.disposalNo}　${record.equipmentName}`,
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
        { label: '鉴定通过', onClick: () => doAction('/eqdisposal/eqDisposal/appraise', record, '鉴定通过', '确认技术鉴定通过', { pass: true }), auth: 'eqdisposal:eq_disposal:appraise' },
        { label: '驳回', color: 'error', onClick: () => doAction('/eqdisposal/eqDisposal/appraise', record, '已驳回', '确认驳回该报废申请', { pass: false }), auth: 'eqdisposal:eq_disposal:appraise' },
      ];
    }
    if (record.status === '1') {
      return [{ label: '处置', onClick: () => doAction('/eqdisposal/eqDisposal/dispose', record, '处置完成', '确认处置并核减台账'), auth: 'eqdisposal:eq_disposal:dispose' }];
    }
    return [];
  }
</script>
