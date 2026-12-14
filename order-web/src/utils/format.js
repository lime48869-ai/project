// 状态、角色与格式化工具
export const ORDER_STATUS = {
  CREATED: { label: '待支付', type: 'warning' },
  PAID: { label: '待备货', type: 'primary' },
  STOCKED: { label: '待配送', type: 'info' },
  DELIVERING: { label: '配送中', type: 'primary' },
  SIGNED: { label: '已签收', type: 'success' },
  CANCELLED: { label: '已取消', type: 'info' },
  REJECTED: { label: '已拒收', type: 'danger' },
  REFUNDED: { label: '已退款', type: 'danger' }
}

export const ORDER_STATUS_OPTIONS = Object.entries(ORDER_STATUS).map(([value, v]) => ({
  value,
  label: v.label
}))

export const TASK_STATUS = {
  PENDING: { label: '待接单', type: 'warning' },
  CLAIMED: { label: '配送中', type: 'primary' },
  DELIVERED: { label: '已送达', type: 'success' },
  REJECTED: { label: '已拒收', type: 'danger' }
}

export const BATCH_STATUS = {
  NORMAL: { label: '在售', type: 'success' },
  PENDING: { label: '待核验', type: 'warning' },
  SOLD_OUT: { label: '已售罄', type: 'info' },
  OFF: { label: '已下架', type: 'danger' }
}

export const ROLE_LABELS = {
  ADMIN: '平台管理员',
  MERCHANT: '直供商户',
  RIDER: '校园骑手',
  STUDENT: '在校学生'
}

export const TRACE_WEB_URL = import.meta.env.VITE_TRACE_WEB_URL || 'http://localhost:5173'

export const money = v => `¥${Number(v || 0).toFixed(2)}`

export const shortDate = v => (v ? String(v).slice(0, 16) : '—')

/** 避免规格与单位重复拼接（如 12 枚 / 盒 · 盒 → 12 枚 / 盒） */
export const formatSpec = (spec, unit) => {
  const s = (spec || '').trim()
  const u = (unit || '').trim()
  if (!s) return u ? `按${u}计价` : '标准规格'
  if (!u || s.includes(u)) return s
  return `${s} · ${u}`
}

/** 下单前展示脱敏溯源码，符合包装涂层保护设计 */
export const maskTraceCode = code => {
  if (!code || code.length < 10) return code || '—'
  return `${code.slice(0, 6)}*******${code.slice(-4)}`
}

export const statusMeta = status => ORDER_STATUS[status] || { label: status, type: 'info' }

export const actionLabel = action => {
  const map = {
    CREATE: '创建订单',
    PAY: '支付',
    STOCK: '备货',
    DELIVER: '商家发车',
    CLAIM: '骑手接单',
    SIGN: '签收',
    CANCEL: '取消',
    REJECT: '拒收',
    REFUND: '退款'
  }
  return map[action] || action
}
