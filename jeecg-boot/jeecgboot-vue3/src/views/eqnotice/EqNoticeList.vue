<template>
  <div>
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">通知中心</h1>
        <p class="eq-page-head__sub">未读 {{ unreadCount }} · 共 {{ totalCount }} 条</p>
      </div>
      <div class="eq-page-head__actions">
        <a-button type="primary" v-auth="'eqnotice:eq_notice:add'" class="eq-page-head__primary" @click="handleAdd">发布公告</a-button>
      </div>
    </section>

    <section class="eq-notice-filter">
      <a-input
        v-model:value="filters.title"
        allow-clear
        placeholder="搜索通知标题"
        class="eq-notice-filter__input"
        @change="onSearch"
      />
      <a-select
        v-model:value="filters.isRead"
        allow-clear
        placeholder="阅读状态"
        class="eq-notice-filter__select"
        :options="readStatusOptions"
        @change="onSearch"
      />
    </section>

    <div v-if="loading" class="eq-notice-empty">
      <a-spin />
    </div>
    <div v-else-if="loadError" class="eq-notice-empty">
      <p>通知加载失败，请检查网络后重试</p>
      <a-button size="small" @click="loadList">重试</a-button>
    </div>
    <div v-else-if="!records.length" class="eq-notice-empty">暂无通知</div>

    <ul v-else class="eq-notice-list">
      <li v-for="record in records" :key="record.id" class="eq-notice-item" :class="{ 'is-read': String(record.isRead) === '1' }">
        <span class="eq-notice-item__dot" :class="String(record.isRead) === '1' ? 'is-empty' : 'is-unread'"></span>
        <div class="eq-notice-item__main">
          <div class="eq-notice-item__row">
            <span class="eq-notice-item__title">{{ record.title }}</span>
            <span class="eq-notice-item__type">{{ typeOf(record) }}</span>
          </div>
          <div class="eq-notice-item__sub">
            <template v-if="applyNo(record)">#{{ applyNo(record) }}</template>
            <span class="eq-notice-item__content">{{ record.content }}</span>
          </div>
        </div>
        <div class="eq-notice-item__side">
          <div class="eq-notice-item__actions">
            <button type="button" class="eq-link" @click="handleDetail(record)">查看</button>
            <Dropdown v-if="moreItems(record).length" :trigger="['click']" :menu="{ items: moreItems(record), onClick: ({ key }) => onMore(key, record) }">
              <button type="button" class="eq-link">更多</button>
            </Dropdown>
          </div>
          <span class="eq-notice-item__time">{{ formatDateTime(record.createTime) }}</span>
        </div>
      </li>
    </ul>

    <div v-if="!loading && !loadError && totalCount > pageSize" class="eq-notice-pager">
      <a-pagination :current="pageNo" :page-size="pageSize" :total="totalCount" size="small" @change="onPageChange" />
    </div>

    <footer class="eq-page-footer">
      <span>普通用户仅见本人通知与全员公告；通知管理员可见全量</span>
    </footer>

    <EqNoticeModal @register="registerModal" @success="handleSuccess"></EqNoticeModal>

    <a-modal v-model:open="statsVisible" title="通知已读统计" :footer="null" destroy-on-close>
      <div v-if="statsLoading" class="eq-read-stats__loading"><a-spin /></div>
      <template v-else>
        <div class="eq-read-stats__title">{{ stats.title }}</div>
        <div class="eq-read-stats__head">
          <span>{{ stats.read }} / {{ stats.total }} 人已读</span>
          <strong>{{ stats.rate }}%</strong>
        </div>
        <a-progress :percent="stats.rate" :show-info="false" />
        <p class="eq-read-stats__hint">全员公告按启用用户数统计；指定接收人的通知按 1 人统计。旧通知没有阅读明细时，以原已读标记为准。</p>
      </template>
    </a-modal>
  </div>
</template>

<script lang="ts" name="eqnotice-eqNotice" setup>
  import { ref, reactive, onMounted, onUnmounted } from 'vue';
  import { Dropdown } from 'ant-design-vue';
  import { useModal } from '/@/components/Modal';
  import EqNoticeModal from './components/EqNoticeModal.vue';
  import { readStatusOptions } from './EqNotice.data';
  import { list, deleteOne, markRead, readStats } from './EqNotice.api';
  import { useUserStore } from '/@/store/modules/user';
  import { usePermission } from '/@/hooks/web/usePermission';
  import { useMessage } from '/@/hooks/web/useMessage';
  import { applyInfo, formatDateTime } from '../equipment/equipmentLookup';

  const userStore = useUserStore();
  const { hasPermission } = usePermission();
  const { createMessage } = useMessage();
  const [registerModal, { openModal }] = useModal();

  const records = ref<any[]>([]);
  const loading = ref(false);
  const loadError = ref(false);
  const totalCount = ref(0);
  const unreadCount = ref(0);
  const pageNo = ref(1);
  const pageSize = ref(10);
  const filters = reactive<{ title?: string; isRead?: string }>({});
  const statsVisible = ref(false);
  const statsLoading = ref(false);
  const stats = reactive({ title: '', total: 0, read: 0, unread: 0, rate: 0 });
  let searchTimer: ReturnType<typeof setTimeout> | null = null;

  function applyNo(record: Recordable) {
    return applyInfo(record.applyId)?.applyNo;
  }

  function typeOf(record: Recordable) {
    const text = `${record.title || ''}${record.content || ''}`;
    if (/超期|逾期/.test(text)) return '超期提醒';
    if (/到期提醒|即将到期/.test(text)) return '到期提醒';
    if (/续借/.test(text)) return '续借成功';
    if (/维修/.test(text)) return '维修通知';
    if (/审批|通过|驳回/.test(text)) return '审批通过';
    return '全员公告';
  }

  async function loadList() {
    loading.value = true;
    loadError.value = false;
    try {
      const res: any = await list({ pageNo: pageNo.value, pageSize: pageSize.value, ...filters });
      records.value = res?.records || res?.list || [];
      totalCount.value = Number(res?.total ?? records.value.length);
    } catch {
      loadError.value = true;
      records.value = [];
      totalCount.value = 0;
    } finally {
      loading.value = false;
    }
  }

  async function loadCounts() {
    try {
      const res: any = await list({ pageNo: 1, pageSize: 1 });
      totalCount.value = Number(res?.total ?? 0);
    } catch {
      totalCount.value = 0;
    }
    try {
      const r: any = await list({ pageNo: 1, pageSize: 1, isRead: '0' });
      unreadCount.value = Number(r?.total ?? 0);
    } catch {
      unreadCount.value = 0;
    }
  }

  function onSearch() {
    pageNo.value = 1;
    if (searchTimer) clearTimeout(searchTimer);
    searchTimer = setTimeout(() => loadList(), 300);
  }

  function onPageChange(page: number) {
    pageNo.value = page;
    loadList();
  }

  function moreItems(record: Recordable) {
    const items: { key: string; label: string; danger?: boolean }[] = [];
    if (String(record.isRead) === '0' && canMarkRead(record)) {
      items.push({ key: 'read', label: '标记已读' });
    }
    if (hasPermission('eqnotice:eq_notice:edit')) {
      items.push({ key: 'edit', label: '编辑' });
      items.push({ key: 'stats', label: '已读统计' });
    }
    if (hasPermission('eqnotice:eq_notice:delete')) {
      items.push({ key: 'delete', label: '删除', danger: true });
    }
    return items;
  }

  function onMore(key: string, record: Recordable) {
    if (key === 'read') handleMarkRead(record);
    else if (key === 'edit') handleEdit(record);
    else if (key === 'stats') handleReadStats(record);
    else if (key === 'delete') handleDelete(record);
  }

  onMounted(() => {
    loadList();
    loadCounts();
  });

  onUnmounted(() => {
    if (searchTimer) clearTimeout(searchTimer);
  });

  function handleAdd() {
    openModal(true, { isUpdate: false, showFooter: true });
  }

  function handleEdit(record: Recordable) {
    openModal(true, { record, isUpdate: true, showFooter: true });
  }

  function handleDetail(record: Recordable) {
    openModal(true, { record, isUpdate: true, showFooter: false });
  }

  async function handleDelete(record: Recordable) {
    await deleteOne({ id: record.id }, handleSuccess);
  }

  function handleSuccess() {
    loadList();
    loadCounts();
  }

  function canMarkRead(record: Recordable) {
    if (hasPermission('eqnotice:eq_notice:edit')) return true;
    // 全员公告（user_id 为空）任何登录用户都可以标记已读，与后端 /read 的守卫一致
    if (!record.userId) return true;
    const userId = userStore.getUserInfo?.userId;
    return String(record.userId) === String(userId);
  }

  async function handleReadStats(record: Recordable) {
    stats.title = record.title || '';
    stats.total = 0;
    stats.read = 0;
    stats.unread = 0;
    stats.rate = 0;
    statsVisible.value = true;
    statsLoading.value = true;
    try {
      const res: any = await readStats({ noticeId: record.id });
      stats.total = Number(res?.total ?? 0);
      stats.read = Number(res?.read ?? 0);
      stats.unread = Number(res?.unread ?? 0);
      stats.rate = Number(res?.rate ?? 0);
    } catch {
      statsVisible.value = false;
    } finally {
      statsLoading.value = false;
    }
  }

  async function handleMarkRead(record: Recordable) {
    try {
      await markRead({ id: record.id });
      createMessage.success('已标记为已读');
      handleSuccess();
    } catch {
      // 失败提示由请求拦截器统一弹出
    }
  }
</script>

<style lang="less" scoped>
  .eq-notice-filter {
    display: flex;
    gap: 12px;
    margin-bottom: 16px;

    &__input {
      width: 240px;
    }

    &__select {
      width: 160px;
    }
  }

  .eq-notice-empty {
    padding: 48px 0;
    text-align: center;
    color: var(--eq-muted);
    font-size: 13px;
  }

  .eq-notice-list {
    list-style: none;
    margin: 0;
    padding: 0;
    border: 1px solid var(--eq-line);
    border-radius: 8px;
    overflow: hidden;
  }

  .eq-notice-item {
    display: flex;
    gap: 14px;
    padding: 16px 20px;
    border-bottom: 1px solid var(--eq-line-soft);
    transition: background 180ms cubic-bezier(0.215, 0.61, 0.355, 1);

    &:last-child {
      border-bottom: 0;
    }

    &:hover {
      background: var(--eq-bg);
    }

    &.is-read .eq-notice-item__title {
      color: var(--eq-muted);
      font-weight: 400;
    }

    &__dot {
      flex: none;
      width: 8px;
      height: 8px;
      margin-top: 7px;
      border-radius: 50%;

      &.is-unread {
        background: var(--eq-brand);
      }

      &.is-empty {
        background: transparent;
        border: 1.5px solid var(--eq-muted);
      }
    }

    &__main {
      flex: 1;
      min-width: 0;
    }

    &__row {
      display: flex;
      align-items: center;
      gap: 10px;
    }

    &__title {
      font-size: 14px;
      font-weight: 600;
      color: var(--eq-ink);
    }

    &__type {
      flex: none;
      font-size: 12px;
      color: var(--eq-secondary);
      background: var(--eq-bg);
      border: 1px solid var(--eq-line);
      border-radius: 4px;
      padding: 1px 8px;
    }

    &__sub {
      display: flex;
      gap: 8px;
      margin-top: 4px;
      font-size: 12px;
      color: var(--eq-muted);
    }

    &__content {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    &__side {
      flex: none;
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      gap: 6px;
    }

    &__actions {
      display: flex;
      gap: 12px;
    }

    &__time {
      font-size: 12px;
      color: var(--eq-muted);
      font-variant-numeric: tabular-nums;
    }
  }

  .eq-notice-pager {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
  }

  .eq-link {
    padding: 0;
    border: 0;
    background: none;
    font: inherit;
    cursor: pointer;
    font-size: 13px;
    color: var(--eq-brand);

    &:hover {
      color: var(--eq-brand-hover);
    }

    &--danger {
      color: var(--eq-status-red);
    }
  }

  .eq-read-stats {
    &__loading {
      padding: 32px 0;
      text-align: center;
    }

    &__title {
      margin-bottom: 12px;
      font-size: 14px;
      font-weight: 600;
      color: var(--eq-ink);
    }

    &__head {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      margin-bottom: 4px;
      font-size: 13px;
      color: var(--eq-secondary);

      strong {
        font-size: 20px;
        color: var(--eq-brand);
        font-variant-numeric: tabular-nums;
      }
    }

    &__hint {
      margin: 12px 0 0;
      font-size: 12px;
      line-height: 1.6;
      color: var(--eq-muted);
    }
  }
</style>
