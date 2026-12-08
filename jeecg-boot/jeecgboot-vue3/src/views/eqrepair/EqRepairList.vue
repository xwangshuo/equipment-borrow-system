<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">维修记录</h1>
        <p class="eq-page-head__sub">故障登记与维修进度跟踪</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqrepair:eq_repair:exportXls'" preIcon="ant-design:export-outlined" @click="onExportXls">导出</a-button>
        <a-button type="primary" v-auth="'eqrepair:eq_repair:add'" class="eq-page-head__primary" @click="handleAdd">新建维修</a-button>
      </div>
    </section>
    <!--引用表格-->
   <BasicTable @register="registerTable" :rowSelection="rowSelection">
     <!--插槽:table标题-->
      <template #tableTitle>
          <j-upload-button  v-auth="'eqrepair:eq_repair:importExcel'" preIcon="ant-design:import-outlined" @click="onImportXls">导入</j-upload-button>

          <a-dropdown v-if="selectedRowKeys.length > 0">
              <template #overlay>
                <a-menu>
                  <a-menu-item key="1" @click="batchHandleDelete">
                    <Icon icon="ant-design:delete-outlined"></Icon>
                    删除
                  </a-menu-item>
                </a-menu>
              </template>
              <a-button v-auth="'eqrepair:eq_repair:deleteBatch'">批量操作
                <Icon icon="mdi:chevron-down"></Icon>
              </a-button>
        </a-dropdown>
        <!-- 高级查询 -->
        <super-query :config="superQueryConfig" @search="handleSuperQuery" />
      </template>
       <!--操作栏-->
      <template #action="{ record }">
        <TableAction :actions="getTableAction(record)" :dropDownActions="getDropDownAction(record)"/>
      </template>
      <!--字段回显插槽-->
      <template v-slot:bodyCell="{ column, record, index, text }">
      </template>
    </BasicTable>
    <!-- 表单区域 -->
    <EqRepairModal @register="registerModal" @success="handleSuccess"></EqRepairModal>

    <footer class="eq-page-footer">
      <span>待派单 → 维修中 → 已完工待验收 → 已验收</span>
      <span>验收通过后，设备自动恢复为正常并按在借数重算可借量</span>
    </footer>
  </div>
</template>

<script lang="ts" name="eqrepair-eqRepair" setup>
  import {ref, reactive, computed, unref} from 'vue';
  import {BasicTable, useTable, TableAction} from '/@/components/Table';
  import {useModal} from '/@/components/Modal';
  import { useListPage } from '/@/hooks/system/useListPage'
  import EqRepairModal from './components/EqRepairModal.vue'
  import {columns, searchFormSchema, superQuerySchema} from './EqRepair.data';
  import {list, deleteOne, batchDelete, getImportUrl,getExportUrl, completeRepair, checkRepair} from './EqRepair.api';
  import { downloadFile } from '/@/utils/common/renderUtils';
  import { useUserStore } from '/@/store/modules/user';
  import { useMessage } from '/@/hooks/web/useMessage';
  import { getDateByPicker } from '/@/utils';
  //日期个性化选择
  const fieldPickers = reactive({
  });
  const queryParam = reactive<any>({});
  const checkedKeys = ref<Array<string | number>>([]);
  const userStore = useUserStore();
  const { createMessage } = useMessage();
  //注册model
  const [registerModal, {openModal}] = useModal();
  //注册table数据
  const { prefixCls,tableContext,onExportXls,onImportXls } = useListPage({
      tableProps:{
           title: '维修记录',
           api: list,
           columns,
           canResize:true,
           defSort: {
             column: 'repairDate',
             order: 'desc'
           },
           formConfig: {
              //labelWidth: 120,
              schemas: searchFormSchema,
              autoSubmitOnEnter:true,
              showAdvancedButton:true,
              fieldMapToNumber: [
              ],
              fieldMapToTime: [
              ],
            },
           actionColumn: {
               // 待派单行有“完成维修/派单/更多”三个按钮，150 放不下，右侧会被裁掉
               width: 190,
               fixed:'right'
            },
            beforeFetch: (params) => {
              if (params && fieldPickers) {
                for (let key in fieldPickers) {
                  if (params[key]) {
                    params[key] = getDateByPicker(params[key], fieldPickers[key]);
                  }
                }
              }
              return Object.assign(params, queryParam);
            },
      },
       exportConfig: {
            name:"eq_repair",
            url: getExportUrl,
            params: queryParam,
          },
          importConfig: {
            url: getImportUrl,
            success: handleSuccess
          },
  })

  const [registerTable, {reload},{ rowSelection, selectedRowKeys }] = tableContext

  // 高级查询配置
  const superQueryConfig = reactive(superQuerySchema);

  /**
   * 高级查询事件：整体替换，避免清空后旧条件仍残留
   */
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
   /**
    * 新增事件
    */
  function handleAdd() {
     openModal(true, {
       isUpdate: false,
       showFooter: true,
     });
  }
   /**
    * 编辑事件
    */
  function handleEdit(record: Recordable) {
     openModal(true, {
       record,
       isUpdate: true,
       showFooter: true,
     });
   }
   /**
    * 详情
   */
  function handleDetail(record: Recordable) {
     openModal(true, {
       record,
       isUpdate: true,
       showFooter: false,
     });
   }
   /**
    * 删除事件
    */
  async function handleDelete(record) {
     await deleteOne({id: record.id}, handleSuccess);
   }
   /**
    * 批量删除事件
    */
  async function batchHandleDelete() {
     await batchDelete({ids: selectedRowKeys.value}, handleSuccess);
   }
   /**
    * 成功回调
    */
  function handleSuccess() {
      (selectedRowKeys.value = []) && reload();
   }
   /**
      * 操作栏
      */
  function getTableAction(record){
       const status = String(record.status);
       const actions: any[] = [];
       if (status === '0') {
         actions.push({
           label: '完成维修',
           auth: 'eqrepair:eq_repair:handle',
           popConfirm: {
             title: '确认该设备已维修完成？',
             confirm: handleFinish.bind(null, record),
             placement: 'topLeft',
           },
         });
         actions.push({
           label: '派单',
           auth: 'eqrepair:eq_repair:dispatch',
           // 派单走 /dispatch：只写维修人且仅待维修单可派，不能复用编辑接口（受理员没有 edit 权限）
           onClick: handleDispatch.bind(null, record),
         });
       }
       if (status === '1') {
         actions.push({
           label: '验收',
           auth: 'eqrepair:eq_repair:check',
           popConfirm: {
             title: '确认维修结果合格、设备可恢复使用？',
             confirm: handleCheck.bind(null, record),
             placement: 'topLeft',
           },
         });
       }
       if (status === '2') {
         actions.push({
           label: '编辑',
           onClick: handleEdit.bind(null, record),
           auth: 'eqrepair:eq_repair:edit'
         });
       }
       return actions;
   }

  async function handleFinish(record) {
    try {
      await completeRepair({ id: record.id });
      createMessage.success('维修已标记完成');
      reload();
    } catch {
      // 失败提示由请求拦截器统一弹出，这里只需保证不产生未处理的 rejection
    }
  }

  /** 派单：复用维修弹窗，提交时只调用 /dispatch 写维修人 */
  function handleDispatch(record) {
    openModal(true, {
      record,
      isUpdate: true,
      showFooter: true,
      dispatch: true,
    });
  }

  async function handleCheck(record) {
    try {
      await checkRepair({ id: record.id });
      createMessage.success('维修验收通过');
      reload();
    } catch {
      // 失败提示由请求拦截器统一弹出
    }
  }
     /**
        * 下拉操作栏
        */
  function getDropDownAction(record){
       return [
         {
           label: '详情',
           onClick: handleDetail.bind(null, record),
         }, {
           label: '删除',
           popConfirm: {
             title: '是否确认删除',
             confirm: handleDelete.bind(null, record),
             placement: 'topLeft',
           },
           auth: 'eqrepair:eq_repair:delete'
         }
       ]
   }




</script>

<style lang="less" scoped>
  :deep(.ant-picker),:deep(.ant-input-number){
    width: 100%;
  }
</style>