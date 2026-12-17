<template>
  <div :class="prefixCls" class="eq-login">
    <!-- 左：仪器仪表面板（深绿 + 黄绿示波线 + 网格） -->
    <aside class="eq-login__stage" aria-hidden="true">
      <!-- 扫频光带：自左向右掠过深绿仪表面板 -->
      <i class="eq-login__scan"></i>
      <div class="eq-login__stage-top">
        <span class="eq-login__stage-mark">
          <img src="../../../assets/images/logo-eq.svg" alt="" />
        </span>
        <span class="eq-login__stage-kicker">LABSHARE / PLATFORM</span>
        <span class="eq-login__stage-tag">资源共建共享</span>
      </div>

      <div class="eq-login__stage-body">
        <p class="eq-login__stage-eyebrow"><i></i>信息系统开发实训 · 实验室资源池</p>
        <h1 class="eq-login__stage-title">把实验室资源<br /><mark>放进一个池子</mark></h1>
        <p class="eq-login__stage-sub">
          设备、场地、耗材同一套状态与台账。<br />
          从申请、审批到借还、维修、报废、盘点，<b>全过程留痕</b>。
        </p>

        <div class="eq-login__readout">
          <div class="eq-login__readout-item">
            <span class="k">MODULES</span>
            <b><EqCountUp :value="7" :pad="2" :delay="560" :duration="900" /></b>
            <span class="l">一级模块</span>
          </div>
          <div class="eq-login__readout-item">
            <span class="k">PAGES</span>
            <b><EqCountUp :value="18" :pad="2" :delay="660" :duration="900" /></b>
            <span class="l">业务页面</span>
          </div>
          <div class="eq-login__readout-item">
            <span class="k">ROLES</span>
            <b><EqCountUp :value="20" :pad="2" :delay="760" :duration="900" /></b>
            <span class="l">业务角色</span>
          </div>
        </div>
      </div>

      <svg class="eq-login__scope" viewBox="0 0 640 220" preserveAspectRatio="none" aria-hidden="true">
        <line class="base" x1="0" y1="150" x2="640" y2="150" />
        <polyline
          id="eq-login-trace"
          class="trace"
          pathLength="1"
          points="0,150 70,150 82,150 90,116 98,184 108,58 120,168 132,150 210,150 222,134 230,166 240,150 320,150 332,104 342,190 352,70 364,156 376,150 470,150 482,126 492,172 502,144 512,150 640,150"
        />
        <polyline
          class="beam"
          pathLength="100"
          points="0,150 70,150 82,150 90,116 98,184 108,58 120,168 132,150 210,150 222,134 230,166 240,150 320,150 332,104 342,190 352,70 364,156 376,150 470,150 482,126 492,172 502,144 512,150 640,150"
        />
        <circle class="node" cx="108" cy="58" r="4" />
        <circle class="node node--2" cx="352" cy="70" r="4" />
        <circle class="node node--3" cx="108" cy="58" r="10" />
        <circle class="node node--3" cx="352" cy="70" r="10" />
        <circle class="probe" r="4">
          <animateMotion dur="8.4s" repeatCount="indefinite" begin="1.2s" rotate="auto">
            <mpath href="#eq-login-trace" />
          </animateMotion>
        </circle>
      </svg>

      <div class="eq-login__stage-foot">
        <span>LAB 01 / 华北理工大学</span>
        <span>2026.12 · 河北唐山</span>
      </div>
    </aside>

    <!-- 右：台面上的表单面板（近色面板，不浮白卡） -->
    <main class="eq-login__main">
      <header class="eq-login__topbar">
        <span class="eq-login__brand">
          <span class="eq-login__logo">
            <img src="../../../assets/images/logo-eq.svg" alt="LabShare Platform" />
          </span>
          <span class="eq-login__brand-name">LabShare Platform</span>
        </span>
        <span class="eq-login__topmeta">SIGN IN / 院系统一账号</span>
      </header>

      <div class="eq-login__body">
        <Alert
          v-if="sessionTimeout"
          class="eq-login__session"
          type="warning"
          show-icon
          message="登录状态已过期，请重新登录"
        />

        <div class="eq-login__form">
          <LoginForm />
          <ForgetPasswordForm />
          <RegisterForm />
          <MobileForm />
          <QrCodeForm />

          <p class="eq-login__hint">首次使用请联系院系设备管理员</p>
        </div>
      </div>

      <footer class="eq-login__footer">
        <span>© {{ year }} 华北理工大学 · 信息管理与信息系统</span>
        <span class="eq-login__version">LABSHARE / 2026.12</span>
      </footer>
    </main>
  </div>
</template>

<script lang="ts" setup>
  import { computed } from 'vue';
  import { Alert } from 'ant-design-vue';
  import EqCountUp from '/@/views/equipment/components/EqCountUp.vue';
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

/* 本页固定使用「台面 BENCH」亮色令牌，不跟随暗色主题变色 */
.@{prefix-cls}.eq-login {
  display: grid;
  grid-template-columns: minmax(0, 1.04fr) minmax(520px, 0.96fr);
  width: 100%;
  min-height: 100vh;
  color: #1a2622;
  background-color: #e6ebe7;
  background-image: linear-gradient(rgba(18, 32, 27, 0.042) 1px, transparent 1px),
    linear-gradient(90deg, rgba(18, 32, 27, 0.042) 1px, transparent 1px);
  background-size: 28px 28px;
  overflow: hidden;
}

/* ---------- 左：仪器仪表面板 ---------- */
.eq-login__stage {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  padding: 38px 52px 32px;
  background-color: #0c2f2c;
  background-image: linear-gradient(rgba(233, 239, 233, 0.055) 1px, transparent 1px),
    linear-gradient(90deg, rgba(233, 239, 233, 0.055) 1px, transparent 1px);
  background-size: 32px 32px;
  color: #e9efe9;
  overflow: hidden;
}

.eq-login__stage-top {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 12px;
}

.eq-login__stage-mark {
  display: inline-flex;
  width: 30px;
  height: 30px;
  padding: 4px;
  border-radius: 5px;
  background: #c9eb5a;
  overflow: hidden;
  flex: none;

  img {
    width: 100%;
    height: 100%;
  }
}

.eq-login__stage-kicker {
  font-family: 'Cascadia Mono', Consolas, monospace;
  font-size: 11px;
  letter-spacing: 0.2em;
  color: rgba(233, 239, 233, 0.74);
}

.eq-login__stage-tag {
  margin-left: auto;
  padding: 4px 9px;
  border: 1px solid rgba(201, 235, 90, 0.5);
  border-radius: 3px;
  font-family: 'Cascadia Mono', Consolas, monospace;
  font-size: 10px;
  letter-spacing: 0.14em;
  color: #c9eb5a;
  white-space: nowrap;
}

.eq-login__stage-body {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  justify-content: center;
  flex: 1;
  max-width: 590px;
  padding: 26px 0 54px;
}

.eq-login__stage-eyebrow {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0;
  font-family: 'Cascadia Mono', Consolas, monospace;
  font-size: 11px;
  letter-spacing: 0.16em;
  color: rgba(233, 239, 233, 0.6);

  i {
    flex: none;
    width: 7px;
    height: 7px;
    background: #c9eb5a;
  }
}

.eq-login__stage-title {
  margin: 24px 0 0;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei',
    sans-serif;
  font-weight: 800;
  font-size: clamp(38px, 4vw, 60px);
  line-height: 1.24;
  letter-spacing: -0.02em;
  color: #e9efe9;

  mark {
    display: inline-block;
    margin-top: 6px;
    margin-left: -4px;
    padding: 0 12px 4px;
    background: #c9eb5a;
    color: #12201b;
    line-height: 1.2;
  }
}

.eq-login__stage-sub {
  margin: 24px 0 0;
  max-width: 470px;
  font-size: 14.5px;
  line-height: 1.9;
  letter-spacing: 0.01em;
  color: rgba(233, 239, 233, 0.66);

  b {
    color: #e9efe9;
    font-weight: 650;
  }
}

.eq-login__readout {
  display: flex;
  width: fit-content;
  margin-top: 36px;
  border-top: 1px solid rgba(233, 239, 233, 0.18);
  border-bottom: 1px solid rgba(233, 239, 233, 0.18);
}

.eq-login__readout-item {
  padding: 13px 28px 12px;
  border-left: 1px solid rgba(233, 239, 233, 0.14);

  &:first-child {
    padding-left: 0;
    border-left: 0;
  }

  .k {
    display: block;
    font-family: 'Cascadia Mono', Consolas, monospace;
    font-size: 9.5px;
    letter-spacing: 0.18em;
    color: #c9eb5a;
  }

  b {
    display: block;
    margin-top: 5px;
    font-family: 'Bahnschrift', 'DIN Alternate', 'Segoe UI', sans-serif;
    font-size: 32px;
    font-weight: 400;
    line-height: 1;
    color: #e9efe9;
    font-variant-numeric: tabular-nums;
  }

  .l {
    display: block;
    margin-top: 7px;
    font-size: 11px;
    color: rgba(233, 239, 233, 0.55);
  }
}

.eq-login__scope {
  position: absolute;
  z-index: 1;
  left: 0;
  bottom: 82px;
  width: 100%;
  height: 178px;
  pointer-events: none;
  opacity: 0.62;

  .base {
    stroke: rgba(233, 239, 233, 0.13);
    stroke-width: 1;
    stroke-dasharray: 3 7;
  }

  .trace {
    fill: none;
    stroke: #c9eb5a;
    stroke-width: 2;
    stroke-linejoin: round;
    stroke-linecap: round;
    vector-effect: non-scaling-stroke;
  }

  .node {
    fill: #c9eb5a;
  }

  .node--2 {
    fill: #e9efe9;
  }

  .node--3 {
    fill: none;
    stroke: rgba(201, 235, 90, 0.42);
    stroke-width: 1;
    vector-effect: non-scaling-stroke;
  }
}

.eq-login__stage-foot {
  position: relative;
  z-index: 2;
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding-top: 15px;
  border-top: 1px solid rgba(233, 239, 233, 0.18);
  font-family: 'Cascadia Mono', Consolas, monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  color: rgba(233, 239, 233, 0.42);
}

/* ---------- 右：台面上的表单 ---------- */
.eq-login__main {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  padding: 0 44px;
  overflow-y: auto;
}

.eq-login__topbar {
  display: flex;
  height: 64px;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.eq-login__brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.eq-login__logo {
  display: inline-flex;
  width: 27px;
  height: 27px;
  overflow: hidden;
  border-radius: 5px;

  img {
    width: 100%;
    height: 100%;
  }
}

.eq-login__brand-name {
  color: #12201b;
  font-size: 14px;
  font-weight: 750;
}

.eq-login__topmeta {
  font-family: 'Cascadia Mono', Consolas, monospace;
  font-size: 10px;
  letter-spacing: 0.16em;
  color: #63716b;
}

.eq-login__body {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px 0 30px;
}

/* 面板：和台面近色（#EDF1ED on #E6EBE7），只靠发丝线和左侧墨条定位 */
.eq-login__form {
  position: relative;
  width: 100%;
  max-width: 424px;
  padding: 30px 32px 24px;
  border: 1px solid #c4cec7;
  border-left: 3px solid #12201b;
  border-radius: 6px;
  background: #edf1ed;
  box-shadow: 7px 7px 0 rgba(18, 32, 27, 0.07);

  &::after {
    content: '';
    position: absolute;
    top: -1px;
    right: 26px;
    width: 36px;
    height: 4px;
    background: #c9eb5a;
  }
}

.eq-login__session {
  width: 100%;
  max-width: 424px;
  margin-bottom: 14px;
  border-radius: 4px;
}

/* 表单标题 */
.eq-login .eq-login-title {
  margin-bottom: 22px;
  text-align: left;

  &::before {
    content: 'SIGN IN / 账号登录';
    display: block;
    margin-bottom: 10px;
    font-family: 'Cascadia Mono', Consolas, monospace;
    font-size: 10px;
    font-weight: 500;
    letter-spacing: 0.18em;
    color: #14655f;
  }

  h2 {
    margin: 0;
    color: #12201b;
    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Microsoft YaHei UI', 'Microsoft YaHei',
      sans-serif;
    font-size: 28px;
    font-weight: 800;
    line-height: 1.25;
    letter-spacing: -0.5px;
  }

  p {
    margin: 8px 0 0;
    color: #63716b;
    font-size: 12.5px;
  }
}

/* 表单 */
.eq-login .ant-form {
  padding: 0 !important;
}

.eq-login .ant-form-item {
  margin-bottom: 15px;
}

.eq-login .ant-form-item-label {
  padding-bottom: 5px;
}

.eq-login .ant-form-item-label > label {
  color: #1a2622;
  font-size: 12.5px;
  font-weight: 650;
}

.eq-login .ant-input-affix-wrapper,
.eq-login .ant-input {
  border-color: #c4cec7;
  border-radius: 4px;
  background: #f3f6f3;
  color: #12201b;
}

.eq-login .ant-input-affix-wrapper {
  padding: 9px 12px;
}

.eq-login .ant-input-affix-wrapper > input.ant-input {
  background: transparent;
}

.eq-login .ant-input-prefix {
  margin-right: 9px;
  color: #63716b;
}

.eq-login .ant-input-affix-wrapper-focused,
.eq-login .ant-input-affix-wrapper:focus-within {
  border-color: #14655f;
  box-shadow: 0 0 0 3px rgba(20, 101, 95, 0.16);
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
  margin-top: 25px;
  overflow: hidden;
  border: 1px solid #c4cec7;
  border-radius: 4px;
  background: #f3f6f3;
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
    color: #485650;
    border-radius: 2px;
    background: rgba(237, 241, 237, 0.92);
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

.eq-login .eq-login__options {
  display: flex;
  margin-top: -2px;
  margin-bottom: 15px;
  align-items: center;
  justify-content: space-between;

  .ant-checkbox-wrapper {
    color: #485650;
    font-size: 12.5px;
  }

  .ant-btn-link {
    height: auto;
    padding: 0;
    color: #14655f;
    font-size: 12.5px;
  }
}

.eq-login .eq-login__error {
  margin-bottom: 12px;
  border-radius: 4px;
  font-size: 12px;
}

.eq-login .eq-login__submit.ant-btn {
  height: 44px;
  border: 0;
  border-radius: 4px;
  color: #c9eb5a;
  font-size: 14px;
  font-weight: 750;
  letter-spacing: 1.2px;
  background: #12201b;
  box-shadow: none;

  &:not(:disabled):hover {
    color: #c9eb5a;
    background: #0c2f2c;
    box-shadow: none;
  }

  &:not(:disabled):active {
    background: #081b17;
  }
}

/* 演示账号 */
.eq-login__demo {
  margin-top: 18px;
}

.eq-login__demo-divider {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #63716b;
  font-size: 11.5px;

  &::before,
  &::after {
    height: 1px;
    flex: 1;
    background: #c4cec7;
    content: '';
  }
}

.eq-login__demo-chips {
  display: flex;
  margin-top: 13px;
  justify-content: center;
  flex-wrap: wrap;
  gap: 8px;
}

.eq-login__demo-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 11px;
  color: #1a2622;
  border: 1px solid #c4cec7;
  border-radius: 4px;
  background: #f3f6f3;
  font-size: 12px;
  cursor: pointer;
  transition: border-color 180ms cubic-bezier(0.215, 0.61, 0.355, 1),
    background-color 180ms cubic-bezier(0.215, 0.61, 0.355, 1), color 180ms cubic-bezier(0.215, 0.61, 0.355, 1);

  .eq-login__demo-account {
    color: #63716b;
    font-family: 'Cascadia Mono', Consolas, monospace;
    font-size: 10.5px;
  }

  &:hover {
    border-color: #12201b;
    background: #edf1ed;

    .eq-login__demo-account {
      color: #14655f;
    }
  }
}

.eq-login__hint {
  margin: 22px 0 0;
  color: #63716b;
  font-size: 12px;
  text-align: center;
}

/* 底部版权条 */
.eq-login__footer {
  position: relative;
  display: flex;
  height: 52px;
  flex: none;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  border-top: 1px solid #c4cec7;
  color: #63716b;
  font-size: 12px;

  .eq-login__version {
    font-family: 'Cascadia Mono', Consolas, monospace;
    font-size: 10.5px;
    letter-spacing: 0.1em;
  }
}

/* 其他登录表单统一留白 */
.eq-login .ant-steps {
  margin-bottom: 18px !important;
}

/* ---------- 移动端 ---------- */
@media (max-width: 1080px) {
  .@{prefix-cls}.eq-login {
    grid-template-columns: 1fr;
    overflow: auto;
  }

  .eq-login__stage {
    display: none;
  }

  .eq-login__main {
    min-height: 100vh;
    padding: 0 20px;
  }

  .eq-login__topmeta {
    display: none;
  }
}

@media (max-width: 480px) {
  .eq-login__topbar {
    height: 56px;
  }

  .eq-login__body {
    padding: 12px 0 22px;
  }

  .eq-login__form {
    padding: 24px 20px 20px;
  }

  .eq-login .eq-login-title h2 {
    font-size: 25px;
  }

  .eq-login__captcha-img {
    width: 100px;
    flex-basis: 100px;
  }

  .eq-login__footer {
    flex-wrap: wrap;
    gap: 4px 10px;
    height: auto;
    min-height: 52px;
    padding: 10px 0;
    font-size: 10.5px;
  }
}

/* ================================================================
   v1.6 台面动效（登录页）：示波描线 + 探头巡航 + 节点声呐环 + 扫频光带 + 读数滚动
   ================================================================ */
.eq-login__scan {
  position: absolute;
  top: -20%;
  bottom: -20%;
  left: 0;
  z-index: 0;
  width: 20%;
  pointer-events: none;
  background: linear-gradient(
    90deg,
    transparent 0%,
    rgba(201, 235, 90, 0.05) 50%,
    rgba(201, 235, 90, 0.13) 88%,
    rgba(201, 235, 90, 0.3) 98%,
    transparent 100%
  );
  transform: translateX(-160%) skewX(-16deg);
  animation: eq-scan-band 9s cubic-bezier(0.45, 0, 0.55, 1) 1.2s infinite;
}

.eq-login__scope {
  .trace {
    stroke-dasharray: 1;
    stroke-dashoffset: 1;
    animation: eq-trace-draw 2s cubic-bezier(0.22, 1, 0.36, 1) 0.35s both;
  }

  .beam {
    fill: none;
    stroke: #ffffff;
    stroke-width: 2.4;
    stroke-linejoin: round;
    stroke-linecap: round;
    vector-effect: non-scaling-stroke;
    stroke-dasharray: 6 94;
    opacity: 0.92;
    animation: eq-beam-run 5.2s linear 2.1s infinite;
  }

  .probe {
    fill: #ffffff;
    filter: drop-shadow(0 0 6px rgba(201, 235, 90, 0.95));
    animation: eq-breathe 1.4s ease-in-out infinite;
  }

  .node--2 {
    transform-box: fill-box;
    transform-origin: center;
    animation: eq-breathe 3s ease-in-out infinite;
  }

  .node--3 {
    transform-box: fill-box;
    transform-origin: center;
    animation: eq-login-ring 2.8s ease-out infinite;
  }

  .node--3:nth-last-of-type(2) {
    animation-delay: 1.4s;
  }
}
@keyframes eq-login-ring {
  0% {
    transform: scale(0.7);
    opacity: 0.9;
  }
  70%,
  100% {
    transform: scale(1.7);
    opacity: 0;
  }
}

/* 左侧文案 / 读数逐级落位，右侧表单随后浮起 */
.eq-login__stage-top {
  animation: eq-fade-in 0.6s ease 0.1s backwards;
}
.eq-login__stage-eyebrow {
  animation: eq-rise-in 0.6s var(--eq-ease-out) 0.18s backwards;
}
.eq-login__stage-title {
  animation: eq-rise-in 0.68s var(--eq-ease-out) 0.24s backwards;
}
.eq-login__stage-sub {
  animation: eq-rise-in 0.68s var(--eq-ease-out) 0.34s backwards;
}
.eq-login__readout {
  animation: eq-rise-in 0.68s var(--eq-ease-out) 0.44s backwards;
}
.eq-login__stage-foot {
  animation: eq-fade-in 0.7s ease 0.6s backwards;
}
.eq-login__topbar {
  animation: eq-fade-in 0.5s ease backwards;
}
.eq-login__form {
  animation: eq-rise-in 0.6s var(--eq-ease-out) 0.15s backwards;
}
.eq-login__footer {
  animation: eq-fade-in 0.6s ease 0.4s backwards;
}
</style>
