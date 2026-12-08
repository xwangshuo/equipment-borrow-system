<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">借还记录</h1>
        <p class="eq-page-head__sub">流水只读，不可手工新增或编辑</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqrecord:eq_record:exportXls'" preIcon="ant-design:export-outlined" @click="onExportXls">
          导出
        </a-button>
      </div>
    </section>
    <!-- 借还记录由借出/归还业务自动生成，页面只提供查询与导出，保证流水不可篡改 -->
    <BasicTable @register="registerTable">
      <template #tableTitle>
        <super-query :config="superQueryConfig" @search="handleSuperQuery" />
      </template>
    </BasicTable>
    <footer class="eq-page-footer">
      <span>流水由借出／归还动作生成，不提供手工新增与编辑，保证审计可信</span>
    </footer>
  </div>
</template>

<script lang="ts" name="eqrecord-eqRecord" setup>
  import { reactive } from 'vue';
  import { BasicTable } from '/@/components/Table';
  import { useListPage } from '/@/hooks/system/useListPage';
  import { columns, searchFormSchema, superQuerySchema } from './EqRecord.data';
  import { list, getExportUrl } from './EqRecord.api';

  const queryParam = reactive<any>({});

  const { tableContext, onExportXls } = useListPage({
    tableProps: {
      title: '借还记录',
      api: list,
      columns,
      canResize: true,
      showActionColumn: false,
      defSort: {
        column: 'borrowTime',
        order: 'desc',
      },
      formConfig: {
        schemas: searchFormSchema,
        autoSubmitOnEnter: true,
        showAdvancedButton: true,
      },
      beforeFetch: (params) => Object.assign(params, queryParam),
    },
    exportConfig: {
      name: '借还流水',
      url: getExportUrl,
      params: queryParam,
    },
  });

  const [registerTable, { reload }] = tableContext;

  const superQueryConfig = reactive(superQuerySchema);

  // 高级查询事件：整体替换，避免清空后旧条件仍残留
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
</script>

<style lang="less" scoped>
  :deep(.ant-picker),
  :deep(.ant-input-number) {
    width: 100%;
  }
</style>
