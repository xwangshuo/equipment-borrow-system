<template>
  <span class="eq-countup" :class="{ 'is-bump': bumping }">{{ text }}</span>
</template>

<script lang="ts" name="eq-countup" setup>
  /**
   * EqCountUp —— 仪表读数滚动（v1.6 台面动效）
   * 首屏从 0 滚到目标值；数据刷新后从旧值滚到新值并轻跳一下。
   * 支持千分位、小数位、前后缀；非数字直接原样显示（如 '—'）。
   * prefers-reduced-motion: reduce 时不做补间，直接落定。
   */
  import { computed, onBeforeUnmount, ref, watch } from 'vue';

  const props = withDefaults(
    defineProps<{
      value: number | string;
      duration?: number;
      delay?: number;
      decimals?: number;
      prefix?: string;
      suffix?: string;
      /** 整数补零位数（如 7 → "07"），0 表示不补 */
      pad?: number;
      /** 数值刷新变化时轻跳反馈 */
      bump?: boolean;
    }>(),
    { duration: 900, delay: 0, decimals: 0, prefix: '', suffix: '', pad: 0, bump: true }
  );

  const reduced =
    typeof window !== 'undefined' && window.matchMedia
      ? window.matchMedia('(prefers-reduced-motion: reduce)').matches
      : false;

  const target = computed<number | null>(() => {
    if (props.value === '' || props.value === null || props.value === undefined) return null;
    const n = Number(props.value);
    return Number.isFinite(n) ? n : null;
  });

  const current = ref(0);
  const shown = ref(false);
  const bumping = ref(false);

  let raf = 0;
  let startTimer: ReturnType<typeof setTimeout> | null = null;
  let bumpTimer: ReturnType<typeof setTimeout> | null = null;

  function fmt(n: number): string {
    return n.toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: props.decimals });
  }

  const text = computed<string>(() => {
    if (target.value === null) {
      return props.value === '' || props.value === null || props.value === undefined ? '—' : String(props.value);
    }
    let body = fmt(current.value);
    if (props.pad && props.decimals === 0) {
      body = body.padStart(props.pad, '0');
    }
    return `${props.prefix}${body}${props.suffix}`;
  });

  function animate(from: number, to: number, duration: number) {
    cancelAnimationFrame(raf);
    const t0 = performance.now();
    const step = (now: number) => {
      const p = Math.min(1, (now - t0) / Math.max(duration, 1));
      const eased = 1 - Math.pow(1 - p, 3);
      current.value = from + (to - from) * eased;
      if (p < 1) {
        raf = requestAnimationFrame(step);
      } else {
        current.value = to;
      }
    };
    raf = requestAnimationFrame(step);
  }

  function run(isFirst: boolean) {
    const to = target.value;
    if (to === null) return;
    if (reduced) {
      if (startTimer) {
        clearTimeout(startTimer);
        startTimer = null;
      }
      current.value = to;
      return;
    }
    // 首次入场，或首次延迟尚未走完就来新数据：清掉旧定时器，按延迟从 0 滚向最新目标
    if (isFirst || startTimer) {
      current.value = 0;
      if (startTimer) clearTimeout(startTimer);
      startTimer = setTimeout(() => {
        startTimer = null;
        animate(0, to, props.duration);
      }, Math.max(props.delay || 0, 0));
      return;
    }
    animate(current.value, to, Math.min(props.duration, 480));
    if (props.bump) {
      bumping.value = false;
      requestAnimationFrame(() => {
        bumping.value = true;
        if (bumpTimer) clearTimeout(bumpTimer);
        bumpTimer = setTimeout(() => (bumping.value = false), 420);
      });
    }
  }

  watch(
    target,
    (to) => {
      if (to === null) return;
      run(!shown.value);
      shown.value = true;
    },
    { immediate: true }
  );

  onBeforeUnmount(() => {
    cancelAnimationFrame(raf);
    if (startTimer) clearTimeout(startTimer);
    if (bumpTimer) clearTimeout(bumpTimer);
  });
</script>

<style scoped lang="less">
  .eq-countup {
    display: inline-block;
    font-variant-numeric: tabular-nums;
    transition: transform 240ms var(--eq-ease-spring);
    will-change: transform;
  }
  .eq-countup.is-bump {
    transform: translateY(-1px) scale(1.05);
  }
</style>