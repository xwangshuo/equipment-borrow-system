<template>
  <BasicModal v-bind="$attrs" @register="registerModal" destroyOnClose :title="title" :maxHeight="500" :width="800" @ok="handleSubmit">
      <!-- 详情态展示审批链路，编辑/新增不展示 -->
      <section v-if="showTimeline && detailRecord" class="eq-timeline">
        <div class="eq-timeline__head">
          <span class="eq-timeline__title">审批链路</span>
          <span class="eq-timeline__state">
            <span class="eq-status" :class="`eq-status--${applyStatusMeta(detailRecord.status).tone}`">
              <i class="eq-status__dot"></i>{{ applyStatusMeta(detailRecord.status).label }}
            </span>
            <span v-if="detailRecord.approveType === '1'" class="eq-timeline__special">特批</span>
          </span>
        </div>
        <div class="eq-timeline__track">
          <div
            v-for="step in detailSteps"
            :key="step.key"
            class="eq-timeline__item"
            :class="`is-${step.state}`"
          >
            <span class="eq-timeline__dot"></span>
            <span class="eq-timeline__label">{{ step.label }}</span>
            <span class="eq-timeline__meta" :title="step.meta">{{ step.meta }}</span>
          </div>
        </div>
      </section>
      <BasicForm @register="registerForm" name="EqApplyForm" />
  </BasicModal>
</template>

<script lang="ts" setup>
    import {ref, computed, unref, reactive} from 'vue';
    import {BasicModal, useModalInner} from '/@/components/Modal';
    import {BasicForm, useForm} from '/@/components/Form/index';
    import {formSchema} from '../EqApply.data';
    import {saveOrUpdate} from '../EqApply.api';
    import { applyStatusMeta } from '../../equipment/applyStatus';
    import { useMessage } from '/@/hooks/web/useMessage';
    import { getDateByPicker } from '/@/utils';
    const { createMessage } = useMessage();
    // Emits声明
    const emit = defineEmits(['register','success']);
    const isUpdate = ref(true);
    const isDetail = ref(false);
    // 详情态的时间线数据
    const detailRecord = ref<any>(null);
    const showTimeline = ref(false);

    interface TimelineStep {
      key: string;
      label: string;
      meta: string;
      state: 'done' | 'active' | 'pending' | 'fail' | 'none';
    }

    function shortTime(value?: string) {
      if (!value) return '';
      return String(value).replace('T', ' ').slice(5, 16);
    }

    /** 审批链路：按状态机推导 提交 → 一级 → 二级 → 借出 → 归还 */
    const detailSteps = computed<TimelineStep[]>(() => {
      const d = detailRecord.value;
      if (!d) return [];
      const status = String(d.status);
      const first = d.firstApprover as string | undefined;
      const approver = d.approver as string | undefined;
      const hasFirst = !!first;
      // 历史上部分单据只写了 approver、没写 first_approver，此时用 approver 兜住一级节点
      const firstPerson = first || approver;
      const twoLevel = status === '6' || (hasFirst && !!approver && first !== approver);
      const rejected = status === '2';
      const rejectedAtSecond = rejected && twoLevel && hasFirst && approver !== first;
      const firstDone = hasFirst || (!!approver && status !== '0');
      const secondDone = twoLevel && !!approver && (hasFirst ? approver !== first : status !== '6' && !rejected);
      const lent = ['3', '4', '5'].includes(status);

      return [
        {
          key: 'submit',
          label: '提交',
          meta: shortTime(d.createTime) || '—',
          state: 'done',
        },
        {
          key: 'first',
          label: '一级审批',
          meta: firstDone
            ? `${firstPerson}${(d.firstApproveTime || d.approveTime) ? ' ' + shortTime(d.firstApproveTime || d.approveTime) : ''}`
            : status === '0'
              ? '待审批'
              : '未记录',
          state: rejected && !rejectedAtSecond ? 'fail' : firstDone ? 'done' : status === '0' ? 'active' : 'pending',
        },
        twoLevel
          ? {
              key: 'second',
              label: '二级审批',
              meta: secondDone
                ? `${approver}${d.approveTime ? ' ' + shortTime(d.approveTime) : ''}`
                : status === '6'
                  ? '待审批'
                  : rejectedAtSecond && approver
                    ? approver
                    : '未记录',
              state: rejectedAtSecond ? 'fail' : secondDone ? 'done' : status === '6' ? 'active' : 'pending',
            }
          : { key: 'second', label: '二级审批', meta: '无需', state: 'none' as const },
        {
          key: 'lend',
          label: '借出',
          meta: lent ? '已登记' : status === '1' ? '待借出' : '—',
          state: lent ? 'done' : status === '1' ? 'active' : 'pending',
        },
        {
          key: 'return',
          label: '归还',
          meta: status === '4' ? '已归还' : status === '5' ? '已超期' : status === '3' ? '借用中' : '—',
          state: status === '4' ? 'done' : status === '5' ? 'fail' : status === '3' ? 'active' : 'pending',
        },
      ];
    });
    //表单配置
    const [registerForm, { setProps,resetFields, setFieldsValue, validate, scrollToField }] = useForm({
        labelWidth: 150,
        schemas: formSchema,
        showActionButtonGroup: false,
        baseColProps: {span: 24},
        baseRowStyle: { padding: "0 20px" }
    });
    //表单赋值
    const [registerModal, {setModalProps, closeModal}] = useModalInner(async (data) => {
        //重置表单
        await resetFields();
        setModalProps({confirmLoading: false,showCancelBtn:!!data?.showFooter,showOkBtn:!!data?.showFooter});
        isUpdate.value = !!data?.isUpdate;
        isDetail.value = !!data?.showFooter;
        detailRecord.value = data?.record || null;
        showTimeline.value = !!data?.record && !data?.showFooter;
        if (unref(isUpdate)) {
            //表单赋值
            await setFieldsValue({
                ...data.record,
            });
        } else if (data?.initialValues) {
            // 新建时带入预填值（设备大厅点“申请借用”会预选设备）
            await setFieldsValue({
                ...data.initialValues,
            });
        }
        // 隐藏底部时禁用整个表单
       setProps({ disabled: !data?.showFooter })
    });
    //日期个性化选择
    const fieldPickers = reactive({
    });
    //设置标题
    const title = computed(() => (!unref(isUpdate) ? '提交借用申请' : !unref(isDetail) ? '借用申请详情' : '编辑借用申请'));
    //表单提交事件
    async function handleSubmit(v) {
        try {
            let values = await validate();
            // 预处理日期数据
            changeDateValue(values);
            setModalProps({confirmLoading: true});
            //提交表单
            await saveOrUpdate(values, isUpdate.value);
            //关闭弹窗
            closeModal();
            //刷新列表
            emit('success');
        } catch ({ errorFields }) {
           if (errorFields) {
             const firstField = errorFields[0];
             if (firstField) {
               scrollToField(firstField.name, { behavior: 'smooth', block: 'center' });
             }
           }
           return Promise.reject(errorFields);
        } finally {
            setModalProps({confirmLoading: false});
        }
    }

    /**
     * 处理日期值
     * @param formData 表单数据
     */
    const changeDateValue = (formData) => {
        if (formData && fieldPickers) {
            for (let key in fieldPickers) {
                if (formData[key]) {
                    formData[key] = getDateByPicker(formData[key], fieldPickers[key]);
                }
            }
        }
    };

</script>

<style lang="less" scoped>
	/** 时间和数字输入框样式 */
  :deep(.ant-input-number) {
    width: 100%;
  }

  :deep(.ant-calendar-picker) {
    width: 100%;
  }

  /* 审批链路（仅详情态）：横向五节点，与表单左右留白对齐 */
  .eq-timeline {
    margin: 0 20px 18px;
    padding: 12px 16px 12px;
    border: 1px solid var(--eq-line);
    border-radius: var(--eq-radius-lg);
    background: var(--eq-bg);
  }

  .eq-timeline__head {
    display: flex;
    margin-bottom: 14px;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }

  .eq-timeline__title {
    color: var(--eq-secondary);
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.2px;
  }

  .eq-timeline__state {
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }

  .eq-timeline__special {
    padding: 0 6px;
    border: 1px solid #d9c8ff;
    border-radius: 3px;
    background: #f6f2ff;
    color: #6f42c1;
    font-size: 12px;
    line-height: 18px;
  }

  .eq-timeline__track {
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
  }

  .eq-timeline__item {
    position: relative;
    min-width: 0;
    text-align: center;
  }

  /* 连接线：从上一节点圆心连到本节点圆心 */
  .eq-timeline__item + .eq-timeline__item::before {
    content: '';
    position: absolute;
    top: 5px;
    right: 50%;
    left: -50%;
    height: 1px;
    background: var(--eq-line);
  }

  .eq-timeline__dot {
    position: relative;
    z-index: 1;
    display: block;
    width: 10px;
    height: 10px;
    margin: 0 auto 9px;
    border: 1.5px solid #d5dae0;
    border-radius: 50%;
    background: var(--eq-bg);
  }

  .eq-timeline__label {
    display: block;
    overflow: hidden;
    color: var(--eq-secondary);
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .eq-timeline__meta {
    display: block;
    margin-top: 3px;
    overflow: hidden;
    color: var(--eq-muted);
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-variant-numeric: tabular-nums;
  }

  .eq-timeline__item.is-done {
    .eq-timeline__dot {
      border-color: var(--eq-ink);
      background: var(--eq-ink);
    }

    .eq-timeline__label {
      color: var(--eq-text);
    }
  }

  .eq-timeline__item.is-active {
    .eq-timeline__dot {
      border-color: var(--eq-brand);
      background: var(--eq-card);
      box-shadow: 0 0 0 3px rgba(9, 105, 218, 0.12);
    }

    .eq-timeline__label {
      color: var(--eq-ink);
      font-weight: 600;
    }
  }

  .eq-timeline__item.is-fail {
    .eq-timeline__dot {
      border-color: var(--eq-status-red);
      background: var(--eq-status-red);
    }

    .eq-timeline__label {
      color: var(--eq-status-red);
    }
  }

  .eq-timeline__item.is-none .eq-timeline__dot {
    border-style: dashed;
  }
</style>