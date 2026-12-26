export function certStatusText(status) {
  const map = { 0: '未认证', 1: '审核中', 2: '已认证', 3: '已驳回' }
  return map[status] ?? '未认证'
}

export function orderStatusText(status) {
  const map = {
    10: '待付款',
    20: '待交付',
    30: '待确认',
    40: '已完成',
    60: '退款中',
    70: '仲裁中',
    80: '已退款',
    90: '已取消',
  }
  return map[status] ?? '未知'
}

export function orderStatusTagType(status) {
  const map = { 10: 'warning', 20: 'primary', 30: 'warning', 40: 'success', 60: 'danger', 70: 'danger', 80: 'info', 90: 'info' }
  return map[status] ?? 'info'
}

export function refundStatusText(status) {
  const map = { 0: '待处理', 1: '已同意', 2: '已拒绝', 3: '仲裁退款', 4: '仲裁驳回' }
  return map[status] ?? '未知'
}

export function refundTagType(status) {
  const map = { 0: 'warning', 1: 'success', 2: 'danger', 3: 'success', 4: 'info' }
  return map[status] ?? 'info'
}

export function operatorRoleText(role) {
  const map = { 0: '买家', 1: '卖家', 2: '管理员', 3: '系统' }
  return map[role] ?? ''
}

export function itemStatusText(status) {
  const map = {
    0: '待审核',
    1: '在售',
    2: '已锁定',
    3: '已售出',
    4: '已下架',
    5: '审核驳回',
    6: '已删除',
  }
  return map[status] ?? '未知'
}

export function itemStatusTagType(status) {
  const map = { 0: 'warning', 1: 'success', 2: 'info', 3: 'info', 4: 'danger', 5: 'danger', 6: 'info' }
  return map[status] ?? 'info'
}

export function offShelfSourceText(source) {
  const map = { 1: '卖家下架', 2: '平台强制下架', 3: '交付后退款' }
  return source ? (map[source] ?? '') : ''
}
