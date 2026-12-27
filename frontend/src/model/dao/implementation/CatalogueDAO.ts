import type { Author, Book, SearchCriteria, Subject } from '../../entities'
import type { CatalogueAccess } from '../access'
import type { HttpClient } from './HttpClient'

export class CatalogueDAO implements CatalogueAccess {
  private books: Book[] = []
  private lastSearch = 0

  constructor(private http: HttpClient) {}

  async load(criteria: SearchCriteria = {}) {
    const search = ++this.lastSearch
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(criteria)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    const result = await this.http.request<Book[]>('/books?' + params)
    if (search === this.lastSearch) this.books = result
    return result
  }

  getList() { return this.books }
  findById(id: number) { return this.http.request<Book>('/books/' + id) }
  authors() { return this.http.request<Author[]>('/authors') }
  subjects() { return this.http.request<Subject[]>('/subjects') }
}
