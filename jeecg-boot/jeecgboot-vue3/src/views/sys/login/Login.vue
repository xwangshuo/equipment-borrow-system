<template>
  <div :class="prefixCls" class="eq-login">
    <!-- 顶部品牌条 -->
    <header class="eq-login__topbar">
      <span class="eq-login__brand">
        <span class="eq-login__logo">
          <img src="../../../assets/images/logo-eq.svg" alt="LabShare Platform" />
        </span>
        <span class="eq-login__brand-name">LabShare Platform</span>
      </span>
    </header>

    <!-- 居中登录列 -->
    <main class="eq-login__main">
      <Alert
        v-if="sessionTimeout"
        class="eq-login__session"
        type="warning"
        show-icon
        message="登录状态已过期，请重新登录"
      />

      <div class="eq-login__card">
        <div class="eq-login__badge">
          <img src="../../../assets/images/logo-eq.svg" alt="LabShare Platform" />
        </div>
        <p class="eq-login__brandline">LabShare Platform</p>

        <LoginForm />
        <ForgetPasswordForm />
        <RegisterForm />
        <MobileForm />
        <QrCodeForm />

        <p class="eq-login__hint">首次使用请联系院系设备管理员</p>
      </div>
    </main>

    <!-- 底部版权条 -->
    <footer class="eq-login__footer">
      <span>© {{ year }} 华北理工大学 · 信息管理与信息系统</span>
      <span class="eq-login__version">v1.0.0</span>
    </footer>
  </div>
</template>

<script lang="ts" setup>
  import { computed } from 'vue';
  import { Alert } from 'ant-design-vue';
  import LoginForm from './LoginForm.vue';
  import ForgetPasswordForm from './ForgetPasswordForm.vue';
  import RegisterForm from './RegisterForm.vue';
  import MobileForm from './MobileForm.vue';
  import QrCodeForm from './QrCodeForm.vue';
  import { useDesign } from '/@/hooks/web/useDesign';
  import { useLoginState } from './useLogin';

  defineProps({
    sessionTimeout: {
      type: Boolean,
    },
  });

  const { prefixCls } = useDesign('login');
  const year = computed(() => new Date().getFullYear());
  const { handleBackLogin } = useLoginState();
  handleBackLogin();
</script>

<style lang="less">
@prefix-cls: ~'@{namespace}-login';

.@{prefix-cls}.eq-login {
  position: relative;
  display: flex;
  width: 100%;
  min-height: 100vh;
  flex-direction: column;
  overflow: auto;
  background: #ffffff;
}

/* 顶部品牌条 */
.eq-login__topbar {
  display: flex;
  height: 60px;
  padding: 0 24px;
  align-items: center;
}

.eq-login__brand {
  display: flex;
  align-items: center;
  gap: 11px;
}

.eq-login__logo {
  display: inline-flex;
  width: 30px;
  height: 30px;
  overflow: hidden;
  border-radius: 8px;

  img {
    width: 100%;
    height: 100%;
  }
}

.eq-login__brand-name {
  color: #17191c;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.2px;
}

/* 居中主体 */
.eq-login__main {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 24px 20px;
}

.eq-login__card {
  width: 100%;
  max-width: 380px;
}

.eq-login__session {
  width: 100%;
  max-width: 380px;
  margin-bottom: 16px;
  border-radius: 6px;
}

.eq-login__badge {
  display: flex;
  width: 64px;
  height: 64px;
  margin: 0 auto 16px;
  overflow: hidden;
  border-radius: 16px;

  img {
    width: 100%;
    height: 100%;
  }
}

.eq-login__brandline {
  margin: 0 0 18px;
  color: #5b6168;
  font-size: 13px;
  text-align: center;
}

/* 标题 */
.eq-login-title {
  margin-bottom: 22px;
  text-align: center;

  h2 {
    margin: 0;
    color: #17191c;
    font-size: 26px;
    font-weight: 600;
    letter-spacing: -0.2px;
  }

  p {
    margin-top: 7px;
    color: #8a9199;
    font-size: 13px;
  }
}

/* 表单 */
.ant-form {
  padding: 0 !important;
}

.ant-form-item {
  margin-bottom: 16px;
}

.ant-form-item-label {
  padding-bottom: 6px;
}

.ant-form-item-label > label {
  color: #2b2f33;
  font-size: 13px;
  font-weight: 500;
}

.ant-input-affix-wrapper,
.ant-input {
  border-radius: 6px;
  background: #fff;
}

.ant-input-affix-wrapper {
  padding: 8px 12px;
}

.ant-input-affix-wrapper > input.ant-input {
  background: transparent;
}

.ant-input-prefix {
  margin-right: 9px;
  color: #8a9199;
}

/* 验证码 */
.eq-login__captcha {
  display: flex;
  margin-bottom: 14px;
  align-items: flex-start;
  gap: 12px;

  .ant-form-item {
    min-width: 0;
    margin-bottom: 0;
    flex: 1;
  }
}

.eq-login__captcha-img {
  position: relative;
  width: 116px;
  height: 38px;
  margin-top: 26px;
  overflow: hidden;
  border: 1px solid #e5e8eb;
  border-radius: 6px;
  background: #f7f8fa;
  cursor: pointer;
  flex: 0 0 116px;

  img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .eq-login__captcha-refresh {
    position: absolute;
    right: 5px;
    bottom: 4px;
    display: inline-flex;
    width: 19px;
    height: 19px;
    color: #5b6168;
    border-radius: 50%;
    background: rgba(255, 255, 255, 0.9);
    opacity: 0;
    transition: opacity 180ms ease;
    align-items: center;
    justify-content: center;

    .anticon {
      font-size: 10px;
    }
  }

  &:hover .eq-login__captcha-refresh {
    opacity: 1;
  }
}

.eq-login__options {
  display: flex;
  margin-top: -2px;
  margin-bottom: 16px;
  align-items: center;
  justify-content: space-between;

  .ant-checkbox-wrapper {
    color: #5b6168;
    font-size: 13px;
  }

  .ant-btn-link {
    height: auto;
    padding: 0;
    color: #0969da;
    font-size: 13px;
  }
}

.eq-login__error {
  margin-bottom: 14px;
  border-radius: 6px;
  font-size: 12px;
}

.eq-login__submit.ant-btn {
  height: 42px;
  border: 0;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.5px;
  background: #17191c;
  box-shadow: none;

  &:not(:disabled):hover {
    background: #2b2f33;
    box-shadow: none;
  }

  &:not(:disabled):active {
    background: #000;
  }
}

/* 演示账号分隔线与胶囊 */
.eq-login__demo {
  margin-top: 18px;
}

.eq-login__demo-divider {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #8a9199;
  font-size: 12px;

  &::before,
  &::after {
    height: 1px;
    flex: 1;
    background: #eef1f3;
    content: '';
  }
}

.eq-login__demo-chips {
  display: flex;
  margin-top: 14px;
  justify-content: center;
  flex-wrap: wrap;
  gap: 10px;
}

.eq-login__demo-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 13px;
  color: #2b2f33;
  border: 1px solid #e5e8eb;
  border-radius: 6px;
  background: #fff;
  font-size: 12px;
  cursor: pointer;
  transition: border-color 180ms cubic-bezier(0.215, 0.61, 0.355, 1),
    background-color 180ms cubic-bezier(0.215, 0.61, 0.355, 1),
    color 180ms cubic-bezier(0.215, 0.61, 0.355, 1);

  .eq-login__demo-account {
    color: #8a9199;
    font-family: 'SFMono-Regular', Consolas, 'Liberation Mono', monospace;
    font-size: 12px;
  }

  &:hover {
    border-color: #0969da;
    background: #eef4fc;

    .eq-login__demo-account {
      color: #0969da;
    }
  }
}

.eq-login__hint {
  margin: 26px 0 0;
  color: #8a9199;
  font-size: 12px;
  text-align: center;
}

/* 底部版权条 */
.eq-login__footer {
  display: flex;
  height: 52px;
  padding: 0 24px;
  border-top: 1px solid #eef1f3;
  color: #8a9199;
  font-size: 12px;
  align-items: center;
  justify-content: center;
  position: relative;

  .eq-login__version {
    position: absolute;
    right: 24px;
  }
}

/* 其他登录表单统一留白 */
.ant-steps {
  margin-bottom: 18px !important;
}

/* ---------- 移动端 ---------- */
@media (max-width: 480px) {
  .eq-login__topbar {
    height: 52px;
    padding: 0 16px;
  }

  .eq-login__main {
    padding: 16px 14px;
  }

  .eq-login__badge {
    width: 56px;
    height: 56px;
  }

  .eq-login__captcha-img {
    width: 100px;
    flex-basis: 100px;
  }

  .eq-login__footer {
    font-size: 11px;

    .eq-login__version {
      position: static;
      margin-left: 8px;
    }
  }
}

/* ---------- 暗色模式 ---------- */
html[data-theme='dark'] {
  .@{prefix-cls}.eq-login {
    background: #0d1117;
  }

  .@{prefix-cls} .eq-login__brand-name,
  .@{prefix-cls} .eq-login-title h2 {
    color: #e6edf3;
  }

  .@{prefix-cls} .eq-login__brandline,
  .@{prefix-cls} .eq-login-title p,
  .@{prefix-cls} .eq-login__hint,
  .@{prefix-cls} .eq-login__footer {
    color: #8b949e;
  }

  .@{prefix-cls} .ant-form-item-label > label {
    color: #c9d1d9;
  }

  .@{prefix-cls} .ant-input-affix-wrapper,
  .@{prefix-cls} .ant-input {
    background: #0d1117;
  }

  .@{prefix-cls} .eq-login__captcha-img {
    border-color: #30363d;
    background: #0d1117;
  }

  .@{prefix-cls} .eq-login__options .ant-checkbox-wrapper {
    color: #c9d1d9;
  }

  .@{prefix-cls} .eq-login__options .ant-btn-link {
    color: #58a6ff;
  }

  .@{prefix-cls} .eq-login__demo-chip {
    border-color: #30363d;
    background: #161b22;
    color: #c9d1d9;

    .eq-login__demo-account {
      color: #8b949e;
    }
  }
}
</style>
