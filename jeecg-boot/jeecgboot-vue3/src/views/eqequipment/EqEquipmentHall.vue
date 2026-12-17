<template>
  <div class="eq-hall">
    <!-- 页头 -->
    <section class="eq-page-head">
      <div class="eq-page-head__copy">
        <h1 class="eq-page-head__title">设备大厅</h1>
        <p class="eq-page-head__sub">
          共 <EqCountUp :value="total" :delay="120" :duration="700" /> 项设备 · 当前可借
          <EqCountUp :value="availableUnits" :delay="200" :duration="700" /> 台 · 图片与库存同源
        </p>
      </div>
      <div class="eq-page-head__actions">
        <a-input-search
          v-model:value="keyword"
          class="eq-hall__search"
          placeholder="搜索设备名称、编号或型号"
          allowClear
          @search="onSearch"
        />
        <a-button v-if="canAccess(LEDGER_PATH)" @click="go(LEDGER_PATH)">台账视图</a-button>
      </div>
    </section>

    <!-- 分类胶囊 + 仅看可借 -->
    <section class="eq-capsules">
      <button
        v-for="c in categoryCapsules"
        :key="c.key"
        type="button"
        class="eq-capsule"
        :aria-pressed="c.key === activeCategory"
        :class="{ 'eq-capsule--active': c.key === activeCategory }"
        @click="activeCategory = c.key"
      >
        {{ c.label }} <span class="eq-capsule__count">{{ c.count }}</span>
      </button>
      <label class="eq-hall__only">
        <a-switch v-model:checked="onlyAvailable" size="small" />
        <span>仅看可借</span>
      </label>
    </section>

    <!-- 加载中 -->
    <div v-if="loading" class="eq-hall__panel">
      <a-skeleton active :paragraph="{ rows: 8 }" />
    </div>

    <!-- 加载失败 -->
    <div v-else-if="loadError" class="eq-hall__panel eq-hall__panel--center">
      <a-empty description="设备列表加载失败">
        <a-button @click="loadList">重新加载</a-button>
      </a-empty>
    </div>

    <!-- 卡片网格：换筛选条件时整组重挂载（filterTick），重播一次交错入场 -->
    <div v-else-if="visibleList.length" :key="filterTick" class="eq-hall__grid">
      <article v-for="(item, i) in visibleList" :key="item.id" class="eq-hall-card" :style="{ '--i': Math.min(i, 12) }">
        <div class="eq-hall-card__media">
          <img
            v-if="showImage(item)"
            :src="item.imageUrl"
            :alt="item.equipmentName"
            loading="lazy"
            @error="onImageError(item.id)"
          />
          <div v-else class="eq-hall-card__placeholder">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <rect x="3" y="4" width="18" height="16" rx="2" />
              <circle cx="8.5" cy="9.5" r="1.5" />
              <path d="M21 16l-5.5-5.5L7 19" />
            </svg>
            <span>暂无图片</span>
          </div>
        </div>

        <div class="eq-hall-card__body">
          <div class="eq-hall-card__head">
            <h3 class="eq-hall-card__title" :title="item.equipmentName">{{ item.equipmentName }}</h3>
            <span class="eq-status" :class="`eq-status--${statusMeta(item).tone}`">
              <i class="eq-status__dot"></i>{{ statusMeta(item).label }}
            </span>
          </div>
          <p class="eq-hall-card__meta">{{ item.equipmentCode }} · {{ item.model || '未填型号' }}</p>
          <p class="eq-hall-card__meta">{{ categoryNameOf(item.categoryId) }} · {{ item.location || '未填位置' }}</p>

          <div class="eq-stock eq-hall-card__stock">
            <span class="eq-stock__num eq-hall-card__num">可借 {{ num(item.availableNum) }} / {{ num(item.totalNum) }}</span>
            <span class="eq-stock__bar">
              <i class="eq-stock__fill" :style="stockStyle(item)"></i>
            </span>
          </div>
        </div>

        <div class="eq-hall-card__foot">
          <a-button v-if="canApply" type="primary" block :disabled="!borrowable(item)" @click="apply(item)">
            {{ borrowable(item) ? '申请借用' : statusMeta(item).label }}
          </a-button>
          <span v-else class="eq-hall-card__hint">当前账号无借用权限</span>
        </div>
      </article>
    </div>

    <!-- 空态 -->
    <div v-else class="eq-hall__panel eq-hall__panel--center">
      <a-empty :description="emptyText">
        <a-button v-if="hasFilter" @click="clearFilter">清除筛选</a-button>
      </a-empty>
    </div>

    <!-- 页脚说明 -->
    <footer class="eq-page-footer">
      <span>可借数量为实时库存，借出后自动扣减；维修中、停用、报废设备不可申请</span>
      <span>显示 {{ visibleList.length }} / {{ total }} 项 · 图片由设备台账维护</span>
    </footer>
  </div>
</template>

<script lang="ts" name="eqequipment-eqEquipmentHall" setup>
  import { computed, onMounted, reactive, ref, watch } from 'vue';
  import { useRouter, useRoute } from 'vue-router';
  import EqCountUp from '/@/views/equipment/components/EqCountUp.vue';
  import { list as listEquipment } from './EqEquipment.api';
  import { list as listCategory } from '../equipment/EqCategory.api';
  import { usePermission } from '/@/hooks/web/usePermission';
  import { usePermissionStore } from '/@/store/modules/permission';

  const LEDGER_PATH = '/equipment-center/eqEquipmentList';
  const APPLY_PATH = '/borrow-center/eqApplyList';

  const router = useRouter();
  const route = useRoute();
  const permissionStore = usePermissionStore();
  const { hasPermission } = usePermission();

  const loading = ref(true);
  const loadError = ref(false);
  const equipmentList = ref<any[]>([]);
  const categories = ref<any[]>([]);
  const total = ref(0);
  const keyword = ref('');
  const searchKey = ref('');
  const activeCategory = ref('all');
  const onlyAvailable = ref(false);
  /** 筛选变化时 +1：卡片网格重挂载，重播一次交错入场（v1.6 动效） */
  const filterTick = ref(0);
  watch([activeCategory, onlyAvailable, searchKey], () => {
    filterTick.value += 1;
  });
  /** 图片加载失败的设备 id，降级为占位图，避免整块破图 */
  const brokenImages = reactive<Record<string, boolean>>({});

  /** 与运营首页同一口径：菜单里能看到的页面才给入口 */
  const accessiblePaths = computed(() => {
    const paths = new Set<string>();
    const walk = (menus: any[]) => {
      (menus || []).forEach((menu) => {
        if (menu.path) paths.add(menu.path);
        if (menu.children?.length) walk(menu.children);
      });
    };
    walk(permissionStore.getBackMenuList);
    return paths;
  });

  function canAccess(path: string) {
    return accessiblePaths.value.has(path);
  }

  const canApply = computed(() => canAccess(APPLY_PATH) && hasPermission('eqapply:eq_apply:add'));

  const availableUnits = computed(() =>
    equipmentList.value.reduce((sum, e) => sum + (borrowable(e) ? num(e.availableNum) : 0), 0)
  );

  const categoryCapsules = computed(() => {
    const counts = new Map<string, number>();
    equipmentList.value.forEach((e) => {
      const key = e.categoryId || 'unknown';
      counts.set(key, (counts.get(key) || 0) + 1);
    });
    const list = categories.value
      .filter((c) => counts.has(c.id))
      .map((c) => ({ key: c.id, label: c.categoryName, count: counts.get(c.id) || 0 }));
    // 分类接口不可用时，仍按台账里出现的分类给胶囊，避免筛选直接消失
    if (!list.length) {
      counts.forEach((count, key) => list.push({ key, label: '未分类', count }));
    }
    return [{ key: 'all', label: '全部', count: equipmentList.value.length }, ...list];
  });

  const visibleList = computed(() => {
    const kw = searchKey.value.trim().toLowerCase();
    return equipmentList.value.filter((e) => {
      if (activeCategory.value !== 'all' && (e.categoryId || 'unknown') !== activeCategory.value) return false;
      if (onlyAvailable.value && !borrowable(e)) return false;
      if (!kw) return true;
      return [e.equipmentName, e.equipmentCode, e.model, e.location]
        .some((v) => String(v || '').toLowerCase().includes(kw));
    });
  });

  const hasFilter = computed(() => activeCategory.value !== 'all' || onlyAvailable.value || !!searchKey.value.trim());
  const emptyText = computed(() => (hasFilter.value ? '没有符合筛选条件的设备' : '暂无设备数据'));

  function num(value: any) {
    const n = Number(value);
    return Number.isFinite(n) ? n : 0;
  }

  /** 卡片状态：与台账的状态色保持一致，可借量归零单独标灰 */
  function statusMeta(item: any): { label: string; tone: 'green' | 'orange' | 'gray' | 'red' } {
    const status = String(item.status);
    if (status === '2') return { label: '维修中', tone: 'orange' };
    if (status === '3') return { label: '已停用', tone: 'gray' };
    if (status === '4') return { label: '已报废', tone: 'red' };
    if (num(item.availableNum) <= 0) return { label: '已借完', tone: 'gray' };
    return { label: '可借', tone: 'green' };
  }

  function borrowable(item: any) {
    return String(item.status) === '1' && num(item.availableNum) > 0;
  }

  function stockStyle(item: any) {
    const totalNum = num(item.totalNum);
    const available = num(item.availableNum);
    const ratio = totalNum > 0 ? Math.min(100, Math.round((available / totalNum) * 100)) : 0;
    const color = String(item.status) === '2' ? '#C2760A' : available === 0 ? '#8A9199' : '#1E8E5A';
    return { width: `${ratio}%`, background: color };
  }

  function categoryNameOf(categoryId?: string) {
    if (!categoryId) return '未分类';
    return categories.value.find((c) => c.id === categoryId)?.categoryName || '未分类';
  }

  function showImage(item: any) {
    return !!item.imageUrl && !brokenImages[item.id];
  }

  function onImageError(id: string) {
    brokenImages[id] = true;
  }

  function onSearch() {
    searchKey.value = keyword.value;
  }

  function clearFilter() {
    activeCategory.value = 'all';
    onlyAvailable.value = false;
    keyword.value = '';
    searchKey.value = '';
  }

  function go(path: string) {
    router.push(path);
  }

  /** 带着设备进入申请页并打开新建弹窗，设备已预选 */
  function apply(item: any) {
    if (!borrowable(item) || !canApply.value) return;
    router.push({ path: APPLY_PATH, query: { action: 'add', equipmentId: item.id } });
  }

  async function loadList() {
    loading.value = true;
    loadError.value = false;
    try {
      const res: any = await listEquipment({ pageNo: 1, pageSize: 500 });
      equipmentList.value = res?.records || [];
      total.value = Number(res?.total ?? equipmentList.value.length);
    } catch {
      equipmentList.value = [];
      total.value = 0;
      loadError.value = true;
    } finally {
      loading.value = false;
    }
  }

  async function loadCategories() {
    try {
      const res: any = await listCategory({ pageNo: 1, pageSize: 200 });
      categories.value = (res?.records || []).slice().sort((a: any, b: any) => num(a.sortNo) - num(b.sortNo));
    } catch {
      // 分类查不到时按“未分类”兜底，不影响浏览与申请
      categories.value = [];
    }
  }

  onMounted(() => {
    // 支持从平台首页搜索直接带入关键词
    const fromQuery = String(route.query.keyword || '').trim();
    if (fromQuery) {
      keyword.value = fromQuery;
      searchKey.value = fromQuery;
    }
    loadList();
    loadCategories();
  });
</script>

<style lang="less" scoped>
  .eq-hall {
    max-width: 1600px;
    margin: 0 auto;
    /* 底部留白：全局"回到顶部"悬浮按钮固定在右下角，滚到底时不压住页脚说明 */
    padding-bottom: 72px;
  }

  .eq-hall__search {
    width: 260px;
  }

  .eq-hall__only {
    display: inline-flex;
    margin-left: auto;
    align-items: center;
    gap: 8px;
    color: var(--eq-secondary);
    font-size: 12px;
    cursor: pointer;
  }

  /* 加载 / 空态 / 异常共用一块白底面板，与表格页的卡片质感一致 */
  .eq-hall__panel {
    padding: 18px;
    border: 1px solid var(--eq-line);
    border-radius: var(--eq-radius-lg);
    background: var(--eq-card);

    &--center {
      padding: 40px 18px;
    }
  }

  .eq-hall__grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(272px, 1fr));
    gap: 16px;
  }

  .eq-hall-card {
    display: flex;
    min-width: 0;
    overflow: hidden;
    border: 1px solid var(--eq-line);
    border-radius: var(--eq-radius-lg);
    background: var(--eq-card);
    flex-direction: column;
    transition: border-color var(--eq-dur) var(--eq-ease);

    &:hover {
      border-color: #c9cfd6;
    }
  }

  .eq-hall-card__media {
    position: relative;
    overflow: hidden;
    border-bottom: 1px solid var(--eq-line-soft);
    background: var(--eq-bg);
    aspect-ratio: 4 / 3;

    img {
      display: block;
      width: 100%;
      height: 100%;
      object-fit: cover;
    }
  }

  .eq-hall-card__placeholder {
    display: flex;
    height: 100%;
    align-items: center;
    justify-content: center;
    color: var(--eq-muted);
    font-size: 12px;
    flex-direction: column;
    gap: 8px;

    svg {
      width: 28px;
      height: 28px;
      color: #c9cfd6;
    }
  }

  .eq-hall-card__body {
    min-width: 0;
    padding: 14px 16px 12px;
    flex: 1;
  }

  .eq-hall-card__head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 8px;
  }

  .eq-hall-card__title {
    margin: 0;
    overflow: hidden;
    color: var(--eq-text);
    font-size: 13px;
    font-weight: 600;
    line-height: 20px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .eq-hall-card__meta {
    margin: 6px 0 0;
    overflow: hidden;
    color: var(--eq-muted);
    font-size: 12px;
    line-height: 18px;
    text-overflow: ellipsis;
    white-space: nowrap;
    font-variant-numeric: tabular-nums;
  }

  .eq-hall-card__stock {
    margin-top: 12px;
  }

  .eq-hall-card__num {
    min-width: 0;
    white-space: nowrap;
  }

  .eq-hall-card__foot {
    padding: 0 16px 16px;
  }

  .eq-hall-card__hint {
    display: block;
    color: var(--eq-muted);
    font-size: 12px;
    line-height: 32px;
    text-align: center;
  }

  @media (max-width: 768px) {
    .eq-page-head__actions {
      flex-wrap: wrap;
    }

    .eq-hall__search {
      width: 100%;
    }

    .eq-hall__only {
      width: 100%;
      margin-left: 0;
      padding-top: 4px;
    }

    .eq-hall__grid {
      grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
      gap: 12px;
    }
  }

  /* ================================================================
     v1.6 台面动效：卡片交错入场、悬停抬升、库存条生长扫光、状态 LED 脉冲
     ================================================================ */
  .eq-hall-card {
    position: relative;
    animation: eq-rise-in 0.55s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 34ms + 60ms);
    transition: transform var(--eq-dur) var(--eq-ease-out), border-color var(--eq-dur) var(--eq-ease-out),
      box-shadow var(--eq-dur) var(--eq-ease-out);

    &:hover {
      transform: translateY(-4px);
      border-color: #a9bbb2;
      box-shadow: 0 16px 30px -20px rgba(12, 47, 44, 0.55);
    }

    /* 顶部信号线：悬停时从左向右亮起 */
    &::before {
      content: '';
      position: absolute;
      left: 0;
      right: 0;
      top: 0;
      z-index: 3;
      height: 2px;
      background: linear-gradient(90deg, var(--eq-lime), var(--eq-teal));
      transform: scaleX(0);
      transform-origin: 0 50%;
      transition: transform 0.42s var(--eq-ease-out);
    }
    &:hover::before {
      transform: scaleX(1);
    }
  }

  .eq-hall-card__media {
    img {
      transition: transform 0.7s var(--eq-ease-out);
    }
    /* 悬停扫光：一道斜向高光掠过设备图 */
    &::after {
      content: '';
      position: absolute;
      inset: 0;
      pointer-events: none;
      background: linear-gradient(105deg, transparent 30%, rgba(201, 235, 90, 0.24) 50%, transparent 70%);
      transform: translateX(-110%);
      transition: transform 0.75s var(--eq-ease-out);
    }
  }
  .eq-hall-card:hover .eq-hall-card__media img {
    transform: scale(1.06);
  }
  .eq-hall-card:hover .eq-hall-card__media::after {
    transform: translateX(110%);
  }
  .eq-hall-card__placeholder svg {
    animation: eq-float 4.6s ease-in-out infinite;
  }

  /* 状态点：可借 → 绿色声呐环；维修中 → 橙色呼吸 */
  .eq-hall-card .eq-status--green .eq-status__dot {
    animation: eq-led-pulse 2.4s ease-out infinite;
  }
  .eq-hall-card .eq-status--orange .eq-status__dot {
    animation: eq-breathe 1.8s ease-in-out infinite;
  }

  /* 库存条：卡片入场后从左侧生长，条内高光循环扫过 */
  .eq-hall-card .eq-stock__fill {
    position: relative;
    overflow: hidden;
    transform-origin: 0 50%;
    animation: eq-bar-grow-x 0.9s var(--eq-ease-out) backwards;
    animation-delay: calc(var(--i, 0) * 34ms + 320ms);

    &::after {
      content: '';
      position: absolute;
      top: 0;
      bottom: 0;
      left: 0;
      width: 55%;
      background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.6), transparent);
      transform: translateX(-120%);
      animation: eq-sheen-x 3s var(--eq-ease-io) infinite;
      animation-delay: calc(var(--i, 0) * 34ms + 1.4s);
    }
  }

  /* 申请借用按钮：悬停轻抬，按压回落 */
  .eq-hall-card__foot .ant-btn {
    transition: transform 0.18s var(--eq-ease-out), box-shadow 0.18s var(--eq-ease-out);

    &:not(:disabled):hover {
      transform: translateY(-1px);
      box-shadow: 0 8px 16px -10px rgba(12, 47, 44, 0.5);
    }
    &:not(:disabled):active {
      transform: translateY(0) scale(0.985);
    }
  }

  /* 加载 / 失败 / 空态面板轻入场 */
  .eq-hall__panel {
    animation: eq-fade-in 0.4s ease backwards;
  }

  /* 暗色模式：补齐本页用到的文字与线条令牌 */
  html[data-theme='dark'] {
    .eq-hall-card__title,
    .eq-hall-card__hint {
      color: #e6edf3;
    }

    .eq-hall-card:hover {
      border-color: #3d444d;
    }
  }
</style>
