export class HttpClient {
  constructor(private baseUrl: string, private onExpired: () => void) {}

  async request<T>(path: string, method = 'GET', body?: object, protectedRoute = false): Promise<T> {
    const headers = new Headers()
    if (body) headers.set('Content-Type', 'application/json')
    const token = sessionStorage.getItem('token')
    if (protectedRoute && token) headers.set('Authorization', 'Bearer ' + token)

    let response: Response
    try {
      response = await fetch(this.baseUrl + path, { method, headers, body: JSON.stringify(body) })
    } catch {
      throw new Error('Serveur inaccessible. Vérifie que l’API de la librairie est démarrée.')
    }
    if (response.status === 401 && protectedRoute && token === sessionStorage.getItem('token')) {
      this.onExpired()
      throw new Error('Ta session a expiré. Reconnecte-toi.')
    }
    if (!response.ok) {
      const data = await response.json().catch(() => null)
      throw new Error(data?.error || 'Erreur HTTP ' + response.status)
    }
    if (response.status === 204) return undefined as T
    return response.json()
  }
}
