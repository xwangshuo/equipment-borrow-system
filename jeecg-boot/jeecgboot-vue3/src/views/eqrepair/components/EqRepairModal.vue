<template>
  <BasicModal v-bind="$attrs" @register="registerModal" destroyOnClose :title="title" :maxHeight="620" :width="800" @ok="handleSubmit">
      <BasicForm @register="registerForm" name="EqRepairForm" />
  </BasicModal>
</template>

<script lang="ts" setup>
    import {ref, computed, unref, reactive} from 'vue';
    import {BasicModal, useModalInner} from '/@/components/Modal';
    import {BasicForm, useForm} from '/@/components/Form/index';
    import {formSchema} from '../EqRepair.data';
    import {saveOrUpdate, dispatchRepair} from '../EqRepair.api';
    import { useMessage } from '/@/hooks/web/useMessage';
    import { getDateByPicker } from '/@/utils';
    const { createMessage } = useMessage();
    // Emits声明
    const emit = defineEmits(['register','success']);
    const isUpdate = ref(true);
    const isDetail = ref(false);
    // 派单模式：复用同一弹窗，提交时只调用 /dispatch 写维修人
    const isDispatch = ref(false);
    //表单配置
    const [registerForm, { setProps,resetFields, setFieldsValue, validate, scrollToField, getFieldsValue, updateSchema }] = useForm({
        labelWidth: 150,
        schemas: formSchema,
        showActionButtonGroup: false,
        baseColProps: {span: 12},
        baseRowStyle: { padding: "0 20px" }
    });
    // 派单模式下只允许填维修人，其余字段禁用，避免"改了却被丢弃"的误解
    // 注意：BasicForm 只认 componentProps.disabled / dynamicDisabled，顶层 disabled 不生效，
    // 因此这里要带上原 componentProps 一起合并，避免把 options/api 覆盖掉
    const NOT_DISPATCH_FIELDS = ['equipmentId', 'repairDate', 'faultDesc', 'cost', 'status', 'finishTime'];
    function lockFields(dispatchMode) {
        updateSchema(
            formSchema
                .filter((item) => NOT_DISPATCH_FIELDS.includes(item.field as string))
                .map((item) => {
                    const originProps = item.componentProps || {};
                    return {
                        field: item.field,
                        componentProps: {
                            ...originProps,
                            disabled: dispatchMode || !!originProps.disabled,
                        },
                    };
                })
        );
    }
    //表单赋值
    const [registerModal, {setModalProps, closeModal}] = useModalInner(async (data) => {
        //重置表单
        await resetFields();
        setModalProps({confirmLoading: false,showCancelBtn:!!data?.showFooter,showOkBtn:!!data?.showFooter});
        isUpdate.value = !!data?.isUpdate;
        isDetail.value = !!data?.showFooter;
        isDispatch.value = !!data?.dispatch;
        if (unref(isUpdate)) {
            //表单赋值
            await setFieldsValue({
                ...data.record,
            });
        }
        // 派单弹窗只留维修人可编辑
        lockFields(unref(isDispatch));
        // 隐藏底部时禁用整个表单
       setProps({ disabled: !data?.showFooter })
    });
    //日期个性化选择
    const fieldPickers = reactive({
    });
    //设置标题
    const title = computed(() =>
      unref(isDispatch) ? '派单' : !unref(isUpdate) ? '新增维修记录' : !unref(isDetail) ? '维修详情' : '编辑维修记录'
    );
    //表单提交事件
    async function handleSubmit(v) {
        try {
            if (unref(isDispatch)) {
              // 派单只提交维修人；其余字段已禁用，不再跑全表必填校验（历史单据可能缺字段）
              const values = getFieldsValue();
              const handler = values.handler ? String(values.handler).trim() : '';
              if (!handler) {
                createMessage.warning('请填写维修人');
                return Promise.reject({ errorFields: [{ name: 'handler' }] });
              }
              setModalProps({confirmLoading: true});
              await dispatchRepair({ id: values.id, handler });
            } else {
              let values = await validate();
              // 预处理日期数据
              changeDateValue(values);
              setModalProps({confirmLoading: true});
              //提交表单
              await saveOrUpdate(values, isUpdate.value);
            }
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
</style>