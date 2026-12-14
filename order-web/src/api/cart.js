import request from '@/utils/request'

export const getCart = () => request.get('/cart')
export const addToCart = data => request.post('/cart', data)
export const updateCartQuantity = (id, quantity) => request.put(`/cart/${id}/quantity`, null, { params: { quantity } })
export const updateCartSelected = (id, selected) => request.put(`/cart/${id}/selected`, null, { params: { selected } })
export const selectAllCart = selected => request.put('/cart/selected', null, { params: { selected } })
export const removeCartItem = id => request.delete(`/cart/${id}`)
export const clearSelectedCart = () => request.delete('/cart/selected')
