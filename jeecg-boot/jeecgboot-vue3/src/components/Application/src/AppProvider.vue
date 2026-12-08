<script lang="ts">
  import { defineComponent, toRefs, ref } from 'vue';
  import { createAppProviderContext } from './useAppContext';
  import { createBreakpointListen } from '/@/hooks/event/useBreakpoint';
  import { prefixCls } from '/@/settings/designSetting';

  const props = {
    /**
     * class style prefix
     */
    prefixCls: { type: String, default: prefixCls },
  };

  export default defineComponent({
    name: 'AppProvider',
    inheritAttrs: false,
    props,
    setup(props, { slots }) {
      // 本项目是桌面端前后端分离系统（机房台账在 PC 上办理），不做移动端降级。
      // 原逻辑：窗口宽度小于 lg 断点时把 isMobile 置真，并把菜单强制改成 SIDEBAR，
      // 顶部导航会整体“跑到左边”变成抽屉菜单，用户明确不接受这种收缩形态。
      // 现在固定 isMobile = false，顶部导航在任何宽度下都保持在上方，
      // 窗口变窄只压缩内容区，不会改变导航结构。
      const isMobile = ref(false);

      // 保留断点监听：screenMap 仍供其他组件读取（栅格、搜索弹窗等），只是不再改写菜单形态
      createBreakpointListen(() => {});

      const { prefixCls } = toRefs(props);

      // Inject variables into the global
      createAppProviderContext({ prefixCls, isMobile });

      return () => slots.default?.();
    },
  });
</script>
