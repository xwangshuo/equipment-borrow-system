<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">场地台账</h1>
        <p class="eq-page-head__sub">实验室、机房、会议室与研讨室的开放时段与容量</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqroom:eq_room:exportXls'" preIcon="ant-design:export-outlined" @click="onExportXls">导出</a-button>
        <a-button type="primary" v-auth="'eqroom:eq_room:add'" class="eq-page-head__primary" @click="handleAdd">新增场地</a-button>
      </div>
    </section>
    <BasicTable @register="registerTable" :rowSelection="rowSelection">
      <template #tableTitle>
        <j-upload-button v-auth="'eqroom:eq_room:importExcel'" preIcon="ant-design:import-outlined" @click="onImportXls">导入</j-upload-button>
        <a-dropdown v-if="selectedRowKeys.length > 0">
          <template #overlay>
            <a-menu>
              <a-menu-item key="1" @click="batchHandleDelete">
                <Icon icon="ant-design:delete-outlined"></Icon>
                删除
              </a-menu-item>
            </a-menu>
          </template>
          <a-button v-auth="'eqroom:eq_room:deleteBatch'">批量操作<Icon icon="mdi:chevron-down"></Icon></a-button>
        </a-dropdown>
        <super-query :config="superQueryConfig" @search="handleSuperQuery" />
      </template>
      <template #action="{ record }">
        <TableAction :actions="getTableAction(record)" :dropDownActions="getDropDownAction(record)" />
      </template>
    </BasicTable>
    <EqRoomModal @register="registerModal" @success="handleSuccess"></EqRoomModal>
  </div>
</template>

<script lang="ts" name="eqroom-eqRoom" setup>
  import { ref, reactive } from 'vue';
  import { BasicTable, useTable, TableAction } from '/@/components/Table';
  import { useModal } from '/@/components/Modal';
  import { useListPage } from '/@/hooks/system/useListPage';
  import EqRoomModal from './components/EqRoomModal.vue';
  import { columns, searchFormSchema, superQuerySchema } from './EqRoom.data';
  import { list, deleteOne, batchDelete, getImportUrl, getExportUrl } from './EqRoom.api';

  const queryParam = reactive<any>({});
  const [registerModal, { openModal }] = useModal();
  const { tableContext, onExportXls, onImportXls } = useListPage({
    tableProps: {
      title: '场地台账',
      api: list,
      columns,
      canResize: true,
      formConfig: { schemas: searchFormSchema, autoSubmitOnEnter: true, showAdvancedButton: true },
      actionColumn: { width: 150, fixed: 'right' },
      beforeFetch: (params) => Object.assign(params, queryParam),
    },
    exportConfig: { name: 'eq_room', url: getExportUrl, params: queryParam },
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

  function handleAdd() {
    openModal(true, { isUpdate: false, showFooter: true });
  }
  function handleEdit(record: Recordable) {
    openModal(true, { record, isUpdate: true, showFooter: true });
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
  }

  function getTableAction(record) {
    return [{ label: '编辑', onClick: handleEdit.bind(null, record), auth: 'eqroom:eq_room:edit' }];
  }
  function getDropDownAction(record) {
    return [
      { label: '详情', onClick: handleDetail.bind(null, record) },
      {
        label: '删除',
        popConfirm: { title: '是否确认删除', confirm: handleDelete.bind(null, record), placement: 'topLeft' },
        auth: 'eqroom:eq_room:delete',
      },
    ];
  }
</script>

<style lang="less" scoped>
  :deep(.ant-picker),
  :deep(.ant-input-number) {
    width: 100%;
  }
</style>
