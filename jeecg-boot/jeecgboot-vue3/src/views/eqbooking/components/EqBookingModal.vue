<template>
  <BasicModal v-bind="$attrs" @register="registerModal" :title="title" @ok="handleSubmit" width="600px" :showOkBtn="!readonly">
    <a-form :model="form" :label-col="{ span: 5 }" :wrapper-col="{ span: 18 }" :disabled="readonly">
      <a-form-item label="场地" required>
        <a-select
          v-model:value="form.roomId"
          show-search
          option-filter-prop="label"
          placeholder="选择开放的场地"
          :options="roomOptions"
          @change="onRoomChange"
        />
      </a-form-item>
      <a-form-item label="预约时段" required>
        <a-range-picker
          v-model:value="form.range"
          show-time
          format="YYYY-MM-DD HH:mm"
          value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 100%"
        />
      </a-form-item>
      <a-form-item label="使用人数">
        <a-input-number v-model:value="form.numPeople" :min="1" :max="form.capacity || 999" style="width: 100%" />
        <span v-if="form.capacity" class="eq-modal-note" style="margin-left: 8px">场地容量 {{ form.capacity }} 人</span>
      </a-form-item>
      <a-form-item label="用途说明" required>
        <a-textarea v-model:value="form.purpose" :rows="3" :maxlength="500" show-count placeholder="如：数据结构课程实验、算法竞赛训练" />
      </a-form-item>
      <a-form-item v-if="readonly" label="状态">
        <span>{{ BOOKING_STATUS[form.status] || form.status }}</span>
      </a-form-item>
      <a-form-item v-if="readonly && form.approveRemark" label="审核意见">
        <span>{{ form.approveRemark }}</span>
      </a-form-item>
    </a-form>
  </BasicModal>
</template>

<script lang="ts" name="eqbooking-eqBooking-modal" setup>
  import { ref, reactive, computed } from 'vue';
  import { BasicModal, useModalInner } from '/@/components/Modal';
  import { useMessage } from '/@/hooks/web/useMessage';
  import dayjs from 'dayjs';
  import { getAvailableRooms, submitBooking } from '../EqBooking.api';
  import { BOOKING_STATUS } from '../EqBooking.data';
  import { ROOM_TYPE } from '/@/views/eqroom/EqRoom.data';

  const emit = defineEmits(['success', 'register']);
  const { createMessage } = useMessage();
  const visible = ref(false);
  const loading = ref(false);
  const readonly = ref(false);
  const form = reactive<any>({ roomId: undefined, range: [], numPeople: 5, purpose: '', capacity: 0, status: '', approveRemark: '' });
  const roomOptions = ref<any[]>([]);

  const title = computed(() => (readonly.value ? '预约详情' : '新建场地预约'));

  function defaultRange() {
    const day = dayjs().add(1, 'day').hour(19).minute(0).second(0);
    return [day.format('YYYY-MM-DD HH:mm:ss'), day.add(2, 'hour').format('YYYY-MM-DD HH:mm:ss')];
  }

  function loadRooms() {
    getAvailableRooms().then((res) => {
      roomOptions.value = (res || []).map((room) => ({
        label: `${room.roomName}（${ROOM_TYPE[room.roomType] || '场地'} · ${room.building || ''}${room.floorNo || ''}）`,
        value: room.id,
        capacity: room.capacity,
      }));
    });
  }
  loadRooms();

  const [registerModal, { setModalProps, closeModal }] = useModalInner(async (data) => {
    setModalProps({ confirmLoading: false });
    readonly.value = !!data?.isUpdate && data?.showFooter === false;
    Object.assign(form, {
      roomId: undefined,
      range: defaultRange(),
      numPeople: 5,
      purpose: '',
      capacity: 0,
      status: '',
      approveRemark: '',
    });
    if (data?.isUpdate && data.record) {
      Object.assign(form, {
        roomId: data.record.roomId,
        range: [data.record.startTime, data.record.endTime],
        numPeople: data.record.numPeople || 1,
        purpose: data.record.purpose || '',
        status: data.record.status,
        approveRemark: data.record.approveRemark || '',
      });
      const room = roomOptions.value.find((r) => r.value === data.record.roomId);
      form.capacity = room?.capacity || 0;
    }
    if (!roomOptions.value.length) {
      loadRooms();
    }
  });

  function onRoomChange(value) {
    const room = roomOptions.value.find((r) => r.value === value);
    form.capacity = room?.capacity || 0;
  }

  async function handleSubmit() {
    if (readonly.value) {
      closeModal();
      return;
    }
    if (!form.roomId) {
      createMessage.warning('请选择场地');
      return;
    }
    if (!form.range || form.range.length !== 2) {
      createMessage.warning('请选择预约时段');
      return;
    }
    if (!form.purpose || !form.purpose.trim()) {
      createMessage.warning('请填写用途说明');
      return;
    }
    setModalProps({ confirmLoading: true });
    try {
      await submitBooking({
        roomId: form.roomId,
        startTime: form.range[0],
        endTime: form.range[1],
        numPeople: form.numPeople,
        purpose: form.purpose,
      });
      createMessage.success('预约提交成功，等待审核');
      closeModal();
      emit('success');
    } finally {
      setModalProps({ confirmLoading: false });
    }
  }
</script>
