import type { Author, Book, Cart, ClientName, ClientRegistration, SearchCriteria, Subject } from '../entities'

export interface CatalogueAccess {
  load(criteria?: SearchCriteria): Promise<Book[]>
  getList(): Book[]
  findById(id: number): Promise<Book>
  authors(): Promise<Author[]>
  subjects(): Promise<Subject[]>
}

export interface AuthAccess {
  register(registration: ClientRegistration): Promise<{ clientId: number }>
  login(name: ClientName, clientId: number): Promise<{ token: string }>
  logout(): Promise<void>
}

export interface CartAccess {
  load(): Promise<Cart>
  add(bookId: number, quantity: number): Promise<void>
  update(bookId: number, quantity: number): Promise<void>
  remove(bookId: number): Promise<void>
  clear(): Promise<void>
  purchase(): Promise<void>
}
