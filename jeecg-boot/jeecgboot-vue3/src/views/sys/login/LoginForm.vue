<template>
  <LoginFormTitle v-show="getShow" class="enter-x" />
  <Form
    class="eq-login-form enter-x"
    :model="formData"
    :rules="getFormRules"
    ref="formRef"
    layout="vertical"
    autocomplete="on"
    v-show="getShow"
    @keypress.enter="handleLogin"
  >
    <FormItem name="account" :label="t('sys.login.userName')" class="enter-x">
      <Input
        size="large"
        v-model:value="formData.account"
        :placeholder="t('sys.login.accountPlaceholder')"
        autocomplete="username"
        class="fix-auto-fill"
      >
        <template #prefix><UserOutlined /></template>
      </Input>
    </FormItem>

    <FormItem name="password" :label="t('sys.login.password')" class="enter-x">
      <InputPassword
        size="large"
        visibilityToggle
        v-model:value="formData.password"
        :placeholder="t('sys.login.passwordPlaceholder')"
        autocomplete="current-password"
        @blur="loadDepartments"
      >
        <template #prefix><LockOutlined /></template>
      </InputPassword>
    </FormItem>

    <FormItem v-if="departList.length > 1" name="loginOrgCode" label="所属部门" class="enter-x">
      <a-select v-model:value="loginOrgCode" size="large" placeholder="请选择所属部门">
        <a-select-option v-for="depart in departList" :key="depart.orgCode" :value="depart.orgCode">
          {{ depart.departName }}
        </a-select-option>
      </a-select>
    </FormItem>

    <a-alert
      v-if="errorMessage"
      class="eq-login__error enter-x"
      type="error"
      show-icon
      closable
      :message="errorMessage"
      @close="errorMessage = ''"
    />

    <div class="eq-login__options enter-x">
      <Checkbox v-model:checked="rememberMe" size="small">
        {{ t('sys.login.rememberMe') }}
      </Checkbox>
      <Button type="link" size="small" @click="setLoginState(LoginStateEnum.RESET_PASSWORD)">
        {{ t('sys.login.forgetPassword') }}
      </Button>
    </div>

    <FormItem class="enter-x">
      <Button
        type="primary"
        size="large"
        block
        class="eq-login__submit"
        @click="handleLogin"
        :loading="loading"
      >
        {{ loading ? '正在登录…' : t('sys.login.loginButton') }}
      </Button>
    </FormItem>

    <div class="eq-login__demo enter-x">
      <div class="eq-login__demo-divider">或使用演示账号</div>
      <div class="eq-login__demo-chips">
        <button type="button" class="eq-login__demo-chip" @click="fillDemoAccount('eqstudent')">
          <span>学生</span><span class="eq-login__demo-account">eqstudent</span>
        </button>
        <button type="button" class="eq-login__demo-chip" @click="fillDemoAccount('eqteacher')">
          <span>教师</span><span class="eq-login__demo-account">eqteacher</span>
        </button>
        <button type="button" class="eq-login__demo-chip" @click="fillDemoAccount('eqkeeper')">
          <span>保管员</span><span class="eq-login__demo-account">eqkeeper</span>
        </button>
      </div>
    </div>
  </Form>

  <!-- 第三方登录相关弹框 -->
  <ThirdModal ref="thirdModalRef"></ThirdModal>
</template>

<script lang="ts" setup>
  import { reactive, ref, toRaw, unref, computed, onMounted, watch } from 'vue';
  import { Checkbox, Form, Input, Button } from 'ant-design-vue';
  import { UserOutlined, LockOutlined } from '@ant-design/icons-vue';
  import LoginFormTitle from './LoginFormTitle.vue';
  import ThirdModal from './ThirdModal.vue';
  import { useI18n } from '/@/hooks/web/useI18n';
  import { useMessage } from '/@/hooks/web/useMessage';

  import { useUserStore } from '/@/store/modules/user';
  import { LoginStateEnum, useLoginState, useFormRules, useFormValid } from './useLogin';
  import { encryptAESCBC } from '/@/utils/cipher';
  import { defHttp } from '/@/utils/http/axios';

  const FormItem = Form.Item;
  const InputPassword = Input.Password;
  const { t } = useI18n();
  const { notification } = useMessage();
  const userStore = useUserStore();

  const REMEMBER_KEY = 'eq_login_remember_account';
  const { setLoginState, getLoginState } = useLoginState();
  const { getFormRules } = useFormRules();

  const formRef = ref();
  const thirdModalRef = ref();
  const loading = ref(false);
  const rememberMe = ref(false);
  const errorMessage = ref('');
  const departList = ref<any[]>([]);
  const loginOrgCode = ref<string | undefined>(undefined);
  // 记录上次查询部门的账号密码组合，避免重复请求触发登录失败计数
  const departQueryKey = ref('');

  const formData = reactive({
    account: '',
    password: '',
  });

  const { validForm } = useFormValid(formRef);
  const getShow = computed(() => unref(getLoginState) === LoginStateEnum.LOGIN);

  watch(
    () => [formData.account, formData.password],
    () => {
      departList.value = [];
      loginOrgCode.value = undefined;
      departQueryKey.value = '';
      if (errorMessage.value) {
        errorMessage.value = '';
      }
    }
  );

  async function loadDepartments() {
    // 密码未输完不发请求，避免错误密码累计登录失败次数
    if (!formData.account || formData.password.length < 6 || departList.value.length) {
      return;
    }
    const queryKey = `${formData.account}\u0000${formData.password}`;
    if (queryKey === departQueryKey.value) {
      return;
    }
    departQueryKey.value = queryKey;
    try {
      const res: any = await defHttp.post(
        {
          url: '/sys/loginGetUserDeparts',
          params: {
            username: formData.account,
            password: encryptAESCBC(formData.password),
            loginType: 'account',
          },
        },
        { isTransformResponse: false, errorMessageMode: 'none' }
      );
      const departs = res?.result?.departs || [];
      if (res?.success && departs.length > 1) {
        departList.value = departs.map((item: any) => ({
          orgCode: item.orgCode,
          departName: item.departName,
        }));
        const currentOrgCode = res.result.currentOrgCode;
        loginOrgCode.value =
          departs.find((item: any) => item.orgCode === currentOrgCode)?.orgCode || departs[0].orgCode;
      }
    } catch {
      departList.value = [];
    }
  }

  async function handleLogin() {
    if (loading.value) return;

    let data;
    try {
      data = await validForm();
    } catch {
      return;
    }
    if (!data) return;

    errorMessage.value = '';
    try {
      loading.value = true;

      // 密码使用AES加密传输
      const encryptedPassword = encryptAESCBC(data.password);
      const { userInfo } = await userStore.login(
        toRaw({
          password: encryptedPassword,
          username: data.account,
          loginOrgCode: loginOrgCode.value,
          mode: 'none', //不要默认的错误提示
        })
      );

      if (rememberMe.value) {
        localStorage.setItem(REMEMBER_KEY, data.account);
      } else {
        localStorage.removeItem(REMEMBER_KEY);
      }

      if (userInfo) {
        notification.success({
          message: t('sys.login.loginSuccessTitle'),
          description: `${t('sys.login.loginSuccessDesc')}: ${userInfo.realname}`,
          duration: 2,
        });
      }
    } catch (error: any) {
      errorMessage.value = formatLoginError(error);
    } finally {
      loading.value = false;
    }
  }

  function formatLoginError(error: any) {
    const message = error?.message ?? error?.msg ?? error;
    if (Array.isArray(message)) {
      return message.join('；');
    }
    if (typeof message === 'string' && message.trim()) {
      return message;
    }
    return t('sys.api.networkExceptionMsg');
  }

  function fillDemoAccount(username = 'admin') {
    formData.account = username;
    formData.password = '123456';
    errorMessage.value = '';
  }

  //初始化记住的账号
  onMounted(() => {
    const rememberedAccount = localStorage.getItem(REMEMBER_KEY);
    if (rememberedAccount) {
      formData.account = rememberedAccount;
      rememberMe.value = true;
    }
  });
</script>
