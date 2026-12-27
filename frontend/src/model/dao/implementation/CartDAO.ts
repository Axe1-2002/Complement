import type { Cart } from '../../entities'
import type { CartAccess } from '../access'
import type { HttpClient } from './HttpClient'

export class CartDAO implements CartAccess {
  constructor(private http: HttpClient) {}

  load() { return this.http.request<Cart>('/cart', 'GET', undefined, true) }
  add(bookId: number, quantity: number) {
    return this.http.request<void>('/cart/items', 'POST', { bookId, quantity }, true)
  }
  update(bookId: number, quantity: number) {
    return this.http.request<void>('/cart/items/' + bookId, 'PUT', { quantity }, true)
  }
  remove(bookId: number) {
    return this.http.request<void>('/cart/items/' + bookId, 'DELETE', undefined, true)
  }
  clear() { return this.http.request<void>('/cart', 'DELETE', undefined, true) }
  purchase() { return this.http.request<void>('/cart/purchase', 'POST', undefined, true) }
}
