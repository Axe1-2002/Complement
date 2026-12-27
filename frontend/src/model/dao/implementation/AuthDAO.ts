import type { ClientName } from '../../entities'
import type { AuthAccess } from '../access'
import type { HttpClient } from './HttpClient'

export class AuthDAO implements AuthAccess {
  constructor(private http: HttpClient) {}

  register(name: ClientName) {
    return this.http.request<{ clientId: number }>('/auth/register', 'POST', name)
  }
  login(name: ClientName, clientId: number) {
    return this.http.request<{ token: string }>('/auth/login', 'POST', { ...name, clientId })
  }
  logout() {
    return this.http.request<void>('/auth/logout', 'POST', undefined, true)
  }
}
