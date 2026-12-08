<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">耗材库存</h1>
        <p class="eq-page-head__sub">低值易耗品按量领用，低于预警线自动标红</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqconsumable:eq_consumable:add'" type="primary" class="eq-page-head__primary" @click="handleAdd">新增耗材</a-button>
      </div>
    </section>

    <section class="eq-capsules">
      <button type="button" class="eq-capsule" :class="{ 'eq-capsule--active': onlyLow }" @click="toggleLow">
        仅看低库存 <span class="eq-capsule__count">{{ lowCount }}</span>
      </button>
      <a class="eq-capsules__clear" @click="reload">刷新</a>
    </section>

    <BasicTable @register="registerTable" :rowSelection="rowSelection">
      <template #action="{ record }">
        <TableAction :actions="getTableAction(record)" :dropDownActions="getDropDownAction(record)" />
      </template>
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'stock'">
          <span class="eq-num" :class="{ 'eq-num--zero': record.lowStock }">{{ record.availableNum }}</span>
          <span style="color: var(--eq-muted)"> / {{ record.totalNum }} {{ record.unit || '' }}</span>
          <a-tag v-if="record.lowStock" color="red" style="margin-left: 8px">低库存</a-tag>
        </template>
      </template>
    </BasicTable>

    <a-modal v-model:open="modalOpen" :title="modalTitle" :confirm-loading="saving" width="640px" @ok="handleSubmit">
      <a-form :model="form" :label-col="{ span: 5 }" :wrapper-col="{ span: 18 }">
        <a-form-item label="耗材编号" required><a-input v-model:value="form.consumableCode" placeholder="如 HC-0011" /></a-form-item>
        <a-form-item label="耗材名称" required><a-input v-model:value="form.consumableName" placeholder="如 网线（超五类）" /></a-form-item>
        <a-form-item label="耗材分类"><a-input v-model:value="form.category" placeholder="网络耗材 / 电子耗材 / 办公耗材" /></a-form-item>
        <a-form-item label="规格"><a-input v-model:value="form.spec" /></a-form-item>
        <a-form-item label="计量单位"><a-input v-model:value="form.unit" placeholder="个 / 盒 / 卷" /></a-form-item>
        <a-form-item label="库存总量"><a-input-number v-model:value="form.totalNum" :min="0" style="width: 100%" /></a-form-item>
        <a-form-item label="预警阈值"><a-input-number v-model:value="form.warnThreshold" :min="0" style="width: 100%" /></a-form-item>
        <a-form-item label="存放位置"><a-input v-model:value="form.location" /></a-form-item>
        <a-form-item label="供应商"><a-input v-model:value="form.supplier" /></a-form-item>
        <a-form-item label="参考单价"><a-input-number v-model:value="form.price" :min="0" :precision="2" style="width: 100%" /></a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="form.status" :options="[{ label: '正常', value: '1' }, { label: '停用', value: '2' }]" />
        </a-form-item>
        <a-form-item label="备注"><a-textarea v-model:value="form.remark" :rows="2" /></a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script lang="ts" name="eqconsumable-eqConsumable" setup>
  import { ref, reactive, computed } from 'vue';
  import { BasicTable, useTable, TableAction } from '/@/components/Table';
  import { useListPage } from '/@/hooks/system/useListPage';
  import { useMessage } from '/@/hooks/web/useMessage';
  import { defHttp } from '/@/utils/http/axios';

  const { createMessage, createConfirm } = useMessage();
  const columns = [
    { title: '耗材编号', align: 'left', dataIndex: 'consumableCode', width: 120 },
    { title: '耗材名称', align: 'left', dataIndex: 'consumableName', width: 180 },
    { title: '分类', align: 'center', dataIndex: 'category', width: 110 },
    { title: '规格', align: 'left', dataIndex: 'spec', width: 150 },
    { title: '库存', align: 'left', dataIndex: 'stock', width: 190 },
    { title: '存放位置', align: 'left', dataIndex: 'location', width: 170 },
    { title: '供应商', align: 'left', dataIndex: 'supplier', ellipsis: true },
    { title: '单价', align: 'right', dataIndex: 'price', width: 80 },
    {
      title: '状态',
      align: 'center',
      dataIndex: 'status',
      width: 80,
      customRender: ({ text }) => (text === '1' ? '正常' : '停用'),
    },
  ];
  const searchFormSchema = [
    { label: '耗材编号', field: 'consumableCode', component: 'Input', colProps: { span: 8 } },
    { label: '耗材名称', field: 'consumableName', component: 'Input', colProps: { span: 8 } },
  ];

  const onlyLow = ref(false);
  const lowCount = ref(0);
  const queryParam = reactive<any>({});

  const { tableContext } = useListPage({
    tableProps: {
      title: '耗材库存',
      api: (params) => defHttp.get({ url: '/eqconsumable/eqConsumable/list', params }),
      columns,
      canResize: true,
      formConfig: { schemas: searchFormSchema as any, autoSubmitOnEnter: true },
      actionColumn: { width: 130, fixed: 'right' },
      beforeFetch: (params) => Object.assign(params, queryParam),
      afterFetch: (list) => {
        lowCount.value = (list || []).filter((i) => i.lowStock).length;
        return onlyLow.value ? (list || []).filter((i) => i.lowStock) : list;
      },
    },
  });
  const [registerTable, { reload }, { rowSelection, selectedRowKeys }] = tableContext;

  function toggleLow() {
    onlyLow.value = !onlyLow.value;
    reload();
  }

  const modalOpen = ref(false);
  const modalTitle = ref('新增耗材');
  const saving = ref(false);
  const isUpdate = ref(false);
  const form = reactive<any>({});
  function reset() {
    Object.assign(form, {
      id: undefined,
      consumableCode: '',
      consumableName: '',
      category: '',
      spec: '',
      unit: '个',
      totalNum: 0,
      warnThreshold: 5,
      location: '',
      supplier: '',
      price: 0,
      status: '1',
      remark: '',
    });
  }
  function handleAdd() {
    reset();
    isUpdate.value = false;
    modalTitle.value = '新增耗材';
    modalOpen.value = true;
  }
  function handleEdit(record) {
    reset();
    Object.assign(form, record);
    isUpdate.value = true;
    modalTitle.value = '编辑耗材';
    modalOpen.value = true;
  }
  async function handleSubmit() {
    if (!form.consumableCode || !form.consumableName) {
      createMessage.warning('请填写耗材编号与名称');
      return;
    }
    saving.value = true;
    try {
      await defHttp.post({ url: isUpdate.value ? '/eqconsumable/eqConsumable/edit' : '/eqconsumable/eqConsumable/add', params: form });
      createMessage.success(isUpdate.value ? '编辑成功' : '添加成功');
      modalOpen.value = false;
      reload();
    } finally {
      saving.value = false;
    }
  }
  function handleDelete(record) {
    createConfirm({
      iconType: 'warning',
      title: '确认删除',
      content: `删除耗材 ${record.consumableName}？`,
      onOk: () =>
        defHttp.delete({ url: '/eqconsumable/eqConsumable/delete', params: { id: record.id } }, { joinParamsToUrl: true }).then(() => reload()),
    });
  }

  function getTableAction(record) {
    return [{ label: '编辑', onClick: handleEdit.bind(null, record), auth: 'eqconsumable:eq_consumable:edit' }];
  }
  function getDropDownAction(record) {
    return [
      {
        label: '删除',
        popConfirm: { title: '是否确认删除', confirm: handleDelete.bind(null, record), placement: 'topLeft' },
        auth: 'eqconsumable:eq_consumable:delete',
      },
    ];
  }
</script>
