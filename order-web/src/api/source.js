import request from '@/utils/request'

/** 已购订单或本商户批次：获取完整溯源履历 */
export const querySource = code => request.get(`/source/trace/${encodeURIComponent(code)}`)

/** 下单前浏览在售批次：获取脱敏产地与质检摘要 */
export const previewSource = code => request.get(`/source/preview/${encodeURIComponent(code)}`)

/** 签发 5 分钟有效的溯源平台跨站核验票据 */
export const issueSourceTicket = code => request.get(`/source/ticket/${encodeURIComponent(code)}`)

export const orderSource = orderId => request.get(`/source/order/${orderId}`)
