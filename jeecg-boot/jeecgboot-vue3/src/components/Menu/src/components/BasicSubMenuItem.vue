<template>
  <BasicMenuItem v-if="!menuHasChildren(item) && getShowMenu" :item="getDisplayItem" :level="level" :theme="theme" :showTitle="showTitle" :isHorizontal="isHorizontal" />
  <SubMenu v-if="menuHasChildren(item) && getShowMenu" :class="[theme]" :key="`submenu-${item.path}`" :popupClassName="prefixCls">
    <template #title>
      <MenuItemContent :item="getDisplayItem" :showTitle="showTitle" :level="level" :isHorizontal="isHorizontal" />
    </template>

    <template v-for="childrenItem in item.children || []" :key="childrenItem.path">
      <BasicSubMenuItem v-bind="$props" :item="childrenItem" />
    </template>
  </SubMenu>
</template>
<script lang="ts">
  import type { Menu as MenuType } from '/@/router/types';
  import { defineComponent, computed, watch, unref } from 'vue';
  import { Menu } from 'ant-design-vue';
  import { useDesign } from '/@/hooks/web/useDesign';
  import { checkChildrenHidden } from '/@/utils/common/compUtils';
  import { itemProps } from '../props';
  import BasicMenuItem from './BasicMenuItem.vue';
  import MenuItemContent from './MenuItemContent.vue';
  import { useBasicRootMenuContext } from '../useBasicMenuContext';
  import { useLocaleStore } from '/@/store/modules/locale';
  import { getMenus } from '/@/router/menus';
  
  export default defineComponent({
    name: 'BasicSubMenuItem',
    isSubMenu: true,
    components: {
      BasicMenuItem,
      SubMenu: Menu.SubMenu,
      MenuItemContent,
    },
    props: itemProps,
    setup(props) {
      const { prefixCls } = useDesign('basic-subMenu');
      const { menuState } = useBasicRootMenuContext();
      const localeStore = useLocaleStore();
      
      const getShowMenu = computed(() => !props.item.meta?.hideMenu);

      // 只有一个可见子菜单且未开启「总是显示父级菜单」时，折叠为普通菜单项，点击直接进入该子菜单
      const getVisibleChildren = computed(() => (props.item.children || []).filter((child) => !child.meta?.hideMenu));

      // 折叠后实际渲染的菜单项：沿用父级的名称与图标，路径取唯一子菜单
      const getDisplayItem = computed(() => {
        const visibleChildren = unref(getVisibleChildren);
        if (props.item.alwaysShow || props.item.meta?.hideChildrenInMenu || visibleChildren.length !== 1) {
          return props.item;
        }
        const child = visibleChildren[0];
        return {
          ...child,
          // 菜单项文案与图标沿用父级配置，路径使用唯一子菜单
          name: props.item.name || child.name,
          title: props.item.title || child.title,
          icon: props.item.icon || child.icon,
          hideMenu: props.item.hideMenu ?? child.hideMenu,
          meta: {
            ...(child.meta || {}),
            title: props.item.meta?.title || child.meta?.title,
            icon: props.item.meta?.icon || child.meta?.icon,
          },
        };
      });

      function menuHasChildren(menuTreeItem: MenuType): boolean {
        const visibleChildren = (menuTreeItem.children || []).filter((child) => !child.meta?.hideMenu);
        // 单子菜单折叠为一层，不再渲染下拉
        if (!menuTreeItem.alwaysShow && !menuTreeItem.meta?.hideChildrenInMenu && visibleChildren.length === 1) {
          return false;
        }
        return (
          !menuTreeItem.meta?.hideChildrenInMenu &&
          Reflect.has(menuTreeItem, 'children') &&
          !!menuTreeItem.children &&
          menuTreeItem.children.length > 0
          &&checkChildrenHidden(menuTreeItem)
        );
      }
      // 代码逻辑说明: 【QQYUN-8691】顶部菜单模式online不显示菜单名显示默认的auto在线表单
      const getMatchingRouterName = (menus, path) => {
        for (let i = 0, len = menus.length; i < len; i++) {
          const item = menus[i];
          if (item.path === path && !item.redirect && !item.paramPath) {
            return item.meta?.title;
          } else if (item.children?.length) {
            const result = getMatchingRouterName(item.children, path);
            if (result) {
              return result;
            }
          }
        }
        return '';
      };

      watch(
        () => menuState.selectedKeys,
        async (value) => {
          const targetPath = unref(getDisplayItem).path;
          if (value.length && value.includes(targetPath)) {
            const menus = await getMenus();
            const getTitle = getMatchingRouterName(menus, targetPath);
            localeStore.setPathTitle(targetPath, getTitle ? getTitle : props.item.name);
          }
        },
        { immediate: true }
      );
      return {
        prefixCls,
        menuHasChildren,
        checkChildrenHidden,
        getShowMenu,
        getDisplayItem,
      };
    },
  });
</script>
<style lang="less">
  // 代码逻辑说明: 【QQYUN-8762】顶部模式下拉菜单颜色统一
  @prefix-cls: ~'@{namespace}-basic-subMenu';
  html[data-theme='light'] {
    // update-begin--author:dsh---date:20261215---for: 浅色顶部导航下拉面板统一为圆角卡片、留白与柔和阴影
    .@{prefix-cls}.ant-menu-light {
      padding: 6px;
      border-radius: 12px;
      box-shadow:
        0 10px 30px rgba(23, 25, 28, 0.1),
        0 2px 6px rgba(23, 25, 28, 0.06);

      .ant-menu-item {
        height: 36px;
        line-height: 36px;
        margin: 2px 0;
        padding: 0 12px !important;
        border-radius: 8px;
        color: #2b2f33;
        font-weight: 500;

        &:hover {
          background-color: #f4f5f7;
          color: #17191c;
        }

        &.ant-menu-item-selected {
          background-color: #f0f2f4;
          color: #17191c;
          font-weight: 600;
        }
      }
    }
    // update-end--author:dsh---date:20261215---for: 浅色顶部导航下拉面板统一为圆角卡片、留白与柔和阴影
    .@{prefix-cls}.ant-menu-dark {
      background-color: var(--header-bg-color);
      color: rgba(255, 255, 255, 0.9);
      &.ant-menu-submenu {
        > .ant-menu {
          background-color: var(--header-bg-color);
        }
      }
      .ant-menu-item-selected {
        background-color: var(--header-active-menu-bg-color);
      }
    }
    //【QQYUN-8922】顶部导航三个点菜单样式调整
    .ant-menu-submenu-placement-bottomLeft.ant-menu-dark.ant-menu-submenu-popup {
      background-color: var(--header-bg-color);
      &.ant-menu-dark.ant-menu-submenu > .ant-menu {
        background-color: var(--header-bg-color);
        color: rgba(255, 255, 255, 0.9);
      }
    }
  }
  // 代码逻辑说明: 【QQYUN-9128】暗黑主题顶部模式下拉菜单颜色统一
  html[data-theme='dark'] {
    @bgcolor:#212121;
    .@{prefix-cls}.ant-menu-dark {
      background-color: @bgcolor;
      &.ant-menu-submenu {
        > .ant-menu {
          background-color: @bgcolor;
        }
      }
    }
    //【QQYUN-8922】顶部导航三个点菜单样式调整
    .ant-menu-submenu-placement-bottomLeft.ant-menu-dark.ant-menu-submenu-popup {
      background-color: @bgcolor;
      &.ant-menu-dark.ant-menu-submenu > .ant-menu {
        background-color: @bgcolor;
        color: rgba(255, 255, 255, 0.9);
      }
    }
  }
</style>
