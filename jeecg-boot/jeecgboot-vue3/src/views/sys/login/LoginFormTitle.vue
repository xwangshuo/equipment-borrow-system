<template>
  <div class="eq-login-title enter-x">
    <h2>{{ isLogin ? '登录' : getFormTitle }}</h2>
    <p>{{ isLogin ? '使用院系分配的账号进入系统' : subTitle }}</p>
  </div>
</template>
<script lang="ts" setup>
  import { computed, unref } from 'vue';
  import { useI18n } from '/@/hooks/web/useI18n';
  import { LoginStateEnum, useLoginState } from './useLogin';

  const { t } = useI18n();
  const { getLoginState } = useLoginState();
  const isLogin = computed(() => unref(getLoginState) === LoginStateEnum.LOGIN);

  const getFormTitle = computed(() => {
    const titleObj = {
      [LoginStateEnum.RESET_PASSWORD]: t('sys.login.forgetFormTitle'),
      [LoginStateEnum.LOGIN]: t('sys.login.signInFormTitle'),
      [LoginStateEnum.REGISTER]: t('sys.login.signUpFormTitle'),
      [LoginStateEnum.MOBILE]: t('sys.login.mobileSignInFormTitle'),
      [LoginStateEnum.QR_CODE]: t('sys.login.qrSignInFormTitle'),
    };
    return titleObj[unref(getLoginState)];
  });

  const subTitle = computed(() => {
    const subTitleObj = {
      [LoginStateEnum.RESET_PASSWORD]: '验证绑定手机号后重置登录密码',
      [LoginStateEnum.REGISTER]: '填写账号信息完成系统注册',
      [LoginStateEnum.MOBILE]: '使用手机号与短信验证码登录',
      [LoginStateEnum.QR_CODE]: '使用移动端扫码安全登录',
    };
    return subTitleObj[unref(getLoginState)] || '';
  });
</script>
