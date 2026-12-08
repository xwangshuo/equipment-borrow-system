<template>
  <div class="eq-apply-page">
    <!-- 页头 -->
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">借用申请</h1>
        <p class="eq-page-head__sub">
          共 {{ totalCount }} 条 · <template v-if="canApprove">待我审批 {{ pendingCount }} 条</template><template v-else>仅本人相关</template>
        </p>
      </div>
      <div class="eq-page-head__actions">
        <a-button v-auth="'eqapply:eq_apply:exportXls'" @click="onExportXls">导出</a-button>
        <a-button type="primary" v-auth="'eqapply:eq_apply:add'" class="eq-page-head__primary" @click="handleAdd">新建申请</a-button>
      </div>
    </section>

    <!-- 状态胶囊筛选 -->
    <section class="eq-capsules">
      <button
        v-for="c in capsuleDefs"
        :key="c.key"
        type="button"
        class="eq-capsule"
        :aria-pressed="activeStatus === c.key"
        :class="{ 'eq-capsule--active': activeStatus === c.key, 'eq-capsule--danger': c.key === '5' }"
        @click="onFilter(c.key)"
      >
        {{ c.label }} <span class="eq-capsule__count">{{ statusCounts[c.key] || 0 }}</span>
      </button>
      <a class="eq-capsules__clear" @click="onClearFilter">清除筛选</a>
    </section>

    <!--引用表格-->
   <BasicTable @register="registerTable" :rowSelection="rowSelection">
     <!--插槽:table标题-->
      <template #tableTitle>
          <j-upload-button  v-auth="'eqapply:eq_apply:importExcel'" preIcon="ant-design:import-outlined" @click="onImportXls">导入</j-upload-button>

          <a-dropdown v-if="selectedRowKeys.length > 0">
              <template #overlay>
                <a-menu>
                  <a-menu-item key="1" @click="batchHandleDelete">
                    <Icon icon="ant-design:delete-outlined"></Icon>
                    删除
                  </a-menu-item>
                </a-menu>
              </template>
              <a-button v-auth="'eqapply:eq_apply:deleteBatch'">批量操作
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
    </BasicTable>

    <!-- 页脚说明 -->
    <footer class="eq-page-footer">
      <span>待审批 → 已通过 / 待二级审批 → 已借出 → 已归还；驳回与取消为终态</span>
      <span>审批与发放分离 · 经办与审计分离</span>
    </footer>
    <!-- 表单区域 -->
    <EqApplyModal @register="registerModal" @success="handleSuccess"></EqApplyModal>

    <!-- 审批弹窗 -->
    <a-modal
      v-model:open="approveVisible"
      :title="approveTitle"
      :confirm-loading="approveLoading"
      ok-text="确定"
      cancel-text="取消"
      @ok="doApprove"
    >
      <p class="eq-modal-note">
        申请单：{{ approveForm.applyNo }}　设备：{{ approveForm.equipmentName }}
      </p>
      <a-textarea
        v-model:value="approveForm.remark"
        :rows="3"
        :maxlength="200"
        :placeholder="approveForm.remarkOnly ? '填写审批意见（只记录意见，不改变申请状态）' : '审批意见，驳回时请写明原因'"
      />
    </a-modal>

    <!-- 归还弹窗 -->
    <a-modal
      v-model:open="returnVisible"
      title="登记归还"
      :confirm-loading="returnLoading"
      ok-text="确认归还"
      cancel-text="取消"
      @ok="doReturn"
    >
      <p class="eq-modal-note">设备：{{ returnForm.equipmentName }}</p>
      <a-textarea
        v-model:value="returnForm.damageDesc"
        :rows="3"
        :maxlength="200"
        placeholder="损坏说明（无损坏可留空）"
      />
    </a-modal>

    <!-- 续借弹窗 -->
    <a-modal
      v-model:open="renewVisible"
      title="续借申请"
      :confirm-loading="renewLoading"
      ok-text="确认续借"
      cancel-text="取消"
      @ok="doRenew"
    >
      <p class="eq-modal-note">
        设备：{{ renewForm.equipmentName }}　当前归还时间：{{ renewForm.currentEnd }}
      </p>
      <a-date-picker
        v-model:value="renewForm.endTime"
        show-time
        value-format="YYYY-MM-DD HH:mm:ss"
        style="width: 100%"
        placeholder="选择新的归还时间"
        :disabled-date="disabledRenewDate"
      />
      <p class="eq-modal-note" style="margin-top: 8px;">新的归还时间必须晚于当前归还时间，不可缩短借用期限。</p>
    </a-modal>
  </div>
</template>

<script lang="ts" name="eqapply-eqApply" setup>
  import {ref, reactive, computed, onMounted} from 'vue';
  import { useRoute } from 'vue-router';
  import {BasicTable, useTable, TableAction} from '/@/components/Table';
  import {useModal} from '/@/components/Modal';
  import { useListPage } from '/@/hooks/system/useListPage'
  import { usePermission } from '/@/hooks/web/usePermission';
  import EqApplyModal from './components/EqApplyModal.vue'
  import {columns, searchFormSchema, superQuerySchema} from './EqApply.data';
  import {list, deleteOne, batchDelete, getImportUrl,getExportUrl, approveApply, approveApply2, approveSpecialApply, remarkApply, lendApply, returnApply, cancelApply, renewApply, getStatusCounts} from './EqApply.api';
  import { useMessage } from '/@/hooks/web/useMessage';
  import { getDateByPicker } from '/@/utils';
  import { invalidateApplies } from '../equipment/equipmentLookup';
  //日期个性化选择
  const fieldPickers = reactive({
  });
  const queryParam = reactive<any>({});
  const { createMessage, createConfirm } = useMessage();
  const route = useRoute();
  const { hasPermission } = usePermission();

  // 审批与归还弹窗状态
  const approveVisible = ref(false);
  const approveLoading = ref(false);
  const approveForm = reactive<any>({ id: '', applyNo: '', equipmentName: '', pass: true, second: false, special: false, remarkOnly: false, remark: '' });
  const approveTitle = computed(() => {
    if (approveForm.remarkOnly) return '代录审批意见';
    if (approveForm.special) return '特批';
    return approveForm.pass ? '审批通过' : '驳回申请';
  });
  const returnVisible = ref(false);
  const returnLoading = ref(false);
  const returnForm = reactive<any>({ id: '', equipmentName: '', damageDesc: '' });
  const renewVisible = ref(false);
  const renewLoading = ref(false);
  const renewForm = reactive<any>({ id: '', equipmentName: '', currentEnd: '', endTime: '' });
  //注册model
  const [registerModal, {openModal}] = useModal();
  //注册table数据
  const { tableContext,onExportXls,onImportXls } = useListPage({
      tableProps:{
           title: '借用申请',
           api: list,
           columns,
           canResize:true,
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
               // 待二级审批行有“二级审批/特批/更多”三个按钮，150 会挤到裁切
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
            name:"eq_apply",
            url: getExportUrl,
            params: queryParam,
          },
          importConfig: {
            url: getImportUrl,
            success: handleSuccess
          },
  })

  const [registerTable, {reload: tableReload},{ rowSelection, selectedRowKeys }] = tableContext

  // 高级查询配置
  const superQueryConfig = reactive(superQuerySchema);

  // 状态胶囊统计与筛选
  const capsuleDefs = [
    { key: '0', label: '待审批' },
    { key: '6', label: '待二级审批' },
    { key: '1', label: '已通过' },
    { key: '3', label: '已借出' },
    { key: '4', label: '已归还' },
    { key: '5', label: '已超期' },
    { key: '2', label: '已驳回' },
    { key: '7', label: '已取消' },
  ];
  const statusCounts = reactive<Record<string, number>>({});
  const totalCount = ref(0);
  const activeStatus = ref<string>('');
  const pendingCount = computed(() => Number(statusCounts['0'] || 0) + Number(statusCounts['6'] || 0));
  /** 待审批数只对审批角色有意义，普通用户看到的计数是本人单据数 */
  const canApprove = computed(() =>
    hasPermission(['eqapply:eq_apply:approve', 'eqapply:eq_apply:approve2', 'eqapply:eq_apply:approveSpecial'])
  );

  function reload() {
    tableReload();
    loadCounts();
  }

  async function loadCounts() {
    try {
      const res: any = await getStatusCounts();
      let total = 0;
      capsuleDefs.forEach((c) => {
        const count = Number(res?.[c.key] ?? 0);
        statusCounts[c.key] = count;
        total += count;
      });
      totalCount.value = total;
    } catch {
      capsuleDefs.forEach((c) => (statusCounts[c.key] = 0));
      totalCount.value = 0;
    }
  }

  function onFilter(key: string) {
    activeStatus.value = key;
    queryParam.status = key;
    tableReload();
  }

  function onClearFilter() {
    activeStatus.value = '';
    delete queryParam.status;
    tableReload();
  }

  onMounted(() => {
    loadCounts();
    // 运营首页“新建申请”带 action=add 进来时，直接打开新建弹窗；
    // 设备大厅还会带上 equipmentId，此时把设备预选进表单
    if (route.query.action === 'add' && hasPermission('eqapply:eq_apply:add')) {
      const equipmentId = route.query.equipmentId ? String(route.query.equipmentId) : '';
      handleAdd(equipmentId ? { equipmentId } : undefined);
    }
  });

  /**
   * 高级查询事件：高级查询条件整体替换，避免清空后旧条件仍残留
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
    * @param initialValues 新建时的预填值，例如从设备大厅带过来的设备
    */
  function handleAdd(initialValues?: Recordable) {
     openModal(true, {
       isUpdate: false,
       showFooter: true,
       initialValues,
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
      // 新单/改单后清掉申请字典缓存，借还记录、通知里才能解析出新的单号
      invalidateApplies();
      selectedRowKeys.value = [];
      reload();
   }
   /**
      * 操作栏
      */
  function getTableAction(record){
       const status = String(record.status);
       const actions: any[] = [];
       if (status === '0') {
         actions.push({
           label: '审批',
           auth: 'eqapply:eq_apply:approve',
           onClick: openApprove.bind(null, record, true, false),
         });
       }
       if (status === '6') {
         actions.push({
           label: '二级审批',
           auth: 'eqapply:eq_apply:approve2',
           onClick: openApprove.bind(null, record, true, true),
         });
         actions.push({
           label: '特批',
           auth: 'eqapply:eq_apply:approveSpecial',
           onClick: openApprove.bind(null, record, true, true, true),
         });
       }
       if (status === '1') {
         actions.push({
           label: '借出',
           auth: 'eqapply:eq_apply:lend',
           onClick: handleLend.bind(null, record),
         });
       }
       if (status === '3' || status === '5') {
         actions.push({
           label: '归还',
           auth: 'eqapply:eq_apply:returnBack',
           onClick: openReturn.bind(null, record),
         });
       }
       return actions;
   }
     /**
        * 下拉操作栏
        */
  function getDropDownAction(record){
       const status = String(record.status);
       const actions: any[] = [
         {
           label: '详情',
           onClick: handleDetail.bind(null, record),
         },
       ];
       if (status === '0') {
         actions.push({
           label: '编辑',
           auth: 'eqapply:eq_apply:edit',
           onClick: handleEdit.bind(null, record),
         });
         actions.push({
           label: '驳回',
           auth: 'eqapply:eq_apply:approve',
           onClick: openApprove.bind(null, record, false, false),
         });
       }
       if (status === '6') {
         actions.push({
           label: '驳回',
           auth: 'eqapply:eq_apply:approve2',
           onClick: openApprove.bind(null, record, false, true),
         });
       }
       // 续借只对“已借出”开放：后端不接受已超期的续借，已超期应先归还
       if (status === '3') {
         actions.push({
           label: '续借',
           auth: 'eqapply:eq_apply:renew',
           onClick: openRenew.bind(null, record),
         });
       }
       if (status === '0' || status === '1' || status === '6') {
         actions.push({
           label: '取消申请',
           auth: 'eqapply:eq_apply:cancel',
           popConfirm: {
             title: '确认取消这条借用申请？',
             confirm: handleCancel.bind(null, record),
             placement: 'topLeft',
           },
         });
       }
       if (status !== '7') {
         actions.push({
           label: '代录意见',
           auth: 'eqapply:eq_apply:remark',
           onClick: openRemark.bind(null, record),
         });
       }
       if (status === '0' || status === '2' || status === '7') {
         actions.push({
           label: '删除',
           popConfirm: {
             title: '是否确认删除',
             confirm: handleDelete.bind(null, record),
             placement: 'topLeft',
           },
           auth: 'eqapply:eq_apply:delete',
         });
       }
       return actions;
   }

  /** 打开审批弹窗 */
  function openApprove(record, pass: boolean, second: boolean, special: boolean = false) {
    approveForm.id = record.id;
    approveForm.applyNo = record.applyNo;
    approveForm.equipmentName = record.equipmentName;
    approveForm.pass = pass;
    approveForm.second = second;
    approveForm.special = special;
    approveForm.remarkOnly = false;
    approveForm.remark = pass ? '同意借用' : '';
    approveVisible.value = true;
  }

  /** 打开代录意见弹窗 */
  function openRemark(record) {
    approveForm.id = record.id;
    approveForm.applyNo = record.applyNo;
    approveForm.equipmentName = record.equipmentName;
    approveForm.pass = true;
    approveForm.second = false;
    approveForm.special = false;
    approveForm.remarkOnly = true;
    approveForm.remark = record.approveRemark || '';
    approveVisible.value = true;
  }

  /** 提交审批或代录意见 */
  async function doApprove() {
    approveLoading.value = true;
    try {
      if (approveForm.remarkOnly) {
        await remarkApply({ id: approveForm.id, remark: approveForm.remark });
        createMessage.success('意见已代录');
        approveVisible.value = false;
        reload();
        return;
      }
      let api = approveApply;
      if (approveForm.special) {
        api = approveSpecialApply;
      } else if (approveForm.second) {
        api = approveApply2;
      }
      await api({ id: approveForm.id, pass: approveForm.pass, remark: approveForm.remark });
      createMessage.success(approveForm.pass ? '审批已提交' : '已驳回');
      approveVisible.value = false;
      reload();
    } finally {
      approveLoading.value = false;
    }
  }

  /** 登记借出 */
  function handleLend(record) {
    createConfirm({
      iconType: 'info',
      title: '确认借出',
      content: `确认将【${record.equipmentName}】登记为已借出？`,
      onOk: async () => {
        await lendApply({ id: record.id });
        createMessage.success('已登记借出');
        reload();
      },
    });
  }

  /** 打开归还弹窗 */
  function openReturn(record) {
    returnForm.id = record.id;
    returnForm.equipmentName = record.equipmentName;
    returnForm.damageDesc = '';
    returnVisible.value = true;
  }

  /** 提交归还 */
  async function doReturn() {
    returnLoading.value = true;
    try {
      await returnApply({ id: returnForm.id, damageDesc: returnForm.damageDesc });
      createMessage.success('归还登记完成');
      returnVisible.value = false;
      reload();
    } finally {
      returnLoading.value = false;
    }
  }

  /** 取消申请 */
  async function handleCancel(record) {
    try {
      await cancelApply({ id: record.id });
      createMessage.success('申请已取消');
      reload();
    } catch {
      // 失败提示由请求拦截器统一弹出
    }
  }

  /** 打开续借弹窗 */
  function openRenew(record) {
    renewForm.id = record.id;
    renewForm.equipmentName = record.equipmentName;
    renewForm.currentEnd = record.endTime ? String(record.endTime).replace('T', ' ').slice(0, 16) : '—';
    renewForm.endTime = '';
    renewVisible.value = true;
  }

  /** 续借日期：禁用早于或等于当前归还时间的日期 */
  function disabledRenewDate(current: any) {
    if (!renewForm.currentEnd || renewForm.currentEnd === '—' || !current) return false;
    const base = new Date(String(renewForm.currentEnd).replace(' ', 'T')).getTime();
    return Number.isFinite(base) && current.valueOf() <= base;
  }

  /** 提交续借 */
  async function doRenew() {
    if (!renewForm.endTime) {
      createMessage.warning('请选择新的归还时间');
      return;
    }
    renewLoading.value = true;
    try {
      await renewApply({ id: renewForm.id, endTime: renewForm.endTime });
      createMessage.success('续借成功');
      renewVisible.value = false;
      reload();
    } finally {
      renewLoading.value = false;
    }
  }




</script>

<style lang="less" scoped>
  :deep(.ant-picker),:deep(.ant-input-number){
    width: 100%;
  }
</style>