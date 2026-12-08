/**
 * Application configuration
 */
import type { ProjectConfig } from '/#/config';

import { PROJ_CFG_KEY } from '/@/enums/cacheEnum';
import projectSetting from '/@/settings/projectSetting';

import { updateHeaderBgColor, updateSidebarBgColor } from '/@/logics/theme/updateBackground';
import { updateColorWeak } from '/@/logics/theme/updateColorWeak';
import { updateGrayMode } from '/@/logics/theme/updateGrayMode';
import { updateDarkTheme } from '/@/logics/theme/dark';
import { changeTheme } from '/@/logics/theme';

import { useAppStore } from '/@/store/modules/app';
import { useLocaleStore } from '/@/store/modules/locale';

import { getCommonStoragePrefix, getStorageShortName } from '/@/utils/env';

import { primaryColor } from '../../build/config/themeConfig';
import { Persistent } from '/@/utils/cache/persistent';
import { deepMerge } from '/@/utils';
import { ThemeEnum, TabsThemeEnum } from '/@/enums/appEnum';
import { MenuModeEnum, MenuTypeEnum } from '/@/enums/menuEnum';

// 业务系统视觉基线版本：升级后首次打开自动应用新的品牌色与布局参数
const DESIGN_VERSION_KEY = '__APP_DESIGN_VERSION__';
const DESIGN_VERSION = '2026.12.equipment-pro-topnav-v4';

// Initial project configuration
export function initAppConfigStore() {
  const localeStore = useLocaleStore();
  const appStore = useAppStore();
  const persistedCfg = Persistent.getLocal(PROJ_CFG_KEY) as ProjectConfig;
  // 布局基线升级时，直接废弃旧的本地项目配置，避免历史缓存里残留的
  // sidebar/inline 菜单模式、深色侧栏经深合并后把左侧栏重新渲染出来。
  const layoutReset = localStorage.getItem(DESIGN_VERSION_KEY) !== DESIGN_VERSION;
  if (layoutReset) {
    Persistent.removeLocal(PROJ_CFG_KEY, true);
  }
  let projCfg: ProjectConfig = deepMerge(projectSetting, layoutReset ? {} : persistedCfg || {});
  // 每次启动都强制回到视觉基线：白色顶部水平导航 + 白色顶栏 + 蓝色主色 + 极简无标签页。
  // 不能只做一次版本重置——窄屏响应式会把 sidebar 写进本地缓存，多标签页也会回写旧配置。
  projCfg.themeColor = '#0969DA';
  projCfg.headerSetting = {
    ...projCfg.headerSetting,
    bgColor: '#ffffff',
    theme: ThemeEnum.LIGHT,
  };
  projCfg.menuSetting = {
    ...projCfg.menuSetting,
    bgColor: '#FFFFFF',
    theme: ThemeEnum.LIGHT,
    type: MenuTypeEnum.TOP_MENU,
    mode: MenuModeEnum.HORIZONTAL,
    split: false,
    topMenuAlign: 'start',
  };
  projCfg.multiTabsSetting = {
    ...projCfg.multiTabsSetting,
    show: false,
    theme: TabsThemeEnum.SIMPLE,
  };
  localStorage.setItem(DESIGN_VERSION_KEY, DESIGN_VERSION);
  const darkMode = appStore.getDarkMode;
  const {
    colorWeak,
    grayMode,
    themeColor,

    headerSetting: { bgColor: headerBgColor } = {},
    menuSetting: { bgColor } = {},
  } = projCfg;
  try {
    if (themeColor && themeColor !== primaryColor) {
      changeTheme(themeColor);
    }

    grayMode && updateGrayMode(grayMode);
    colorWeak && updateColorWeak(colorWeak);
  } catch (error) {
    console.log(error);
  }
  appStore.setProjectConfig(projCfg);

  // init dark mode
  updateDarkTheme(darkMode);
  if (darkMode === ThemeEnum.DARK) {
    updateHeaderBgColor();
    updateSidebarBgColor();
  } else {
    headerBgColor && updateHeaderBgColor(headerBgColor);
    bgColor && updateSidebarBgColor(bgColor);
  }
  // init store
  localeStore.initLocale();

  setTimeout(() => {
    clearObsoleteStorage();
  }, 16);
}

/**
 * As the version continues to iterate, there will be more and more cache keys stored in localStorage.
 * This method is used to delete useless keys
 */
export function clearObsoleteStorage() {
  const commonPrefix = getCommonStoragePrefix();
  const shortPrefix = getStorageShortName();

  [localStorage, sessionStorage].forEach((item: Storage) => {
    Object.keys(item).forEach((key) => {
      if (key && key.startsWith(commonPrefix) && !key.startsWith(shortPrefix)) {
        item.removeItem(key);
      }
    });
  });
}
