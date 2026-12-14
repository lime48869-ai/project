import request from '@/utils/request'

export const createReview = data => request.post('/reviews', data)
export const reviewsByProduct = productId => request.get(`/reviews/product/${productId}`)
export const myReviews = () => request.get('/reviews/my')
