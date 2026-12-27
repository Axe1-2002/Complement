export interface Author {
  id: number
  firstName: string
  lastName: string
  birthDate?: string
}

export interface Subject {
  id: number
  name: string
}

export interface Book {
  id: number
  title: string
  author: Author
  subject: Subject
  price: number
  isbn: string
  pageCount: number
  publishYear: number
  stockQuantity: number
}

export interface SearchCriteria {
  title?: string
  authorId?: number
  subjectId?: number
  maxPrice?: number
}

export interface ClientName {
  firstName: string
  lastName: string
}

export interface ClientRegistration extends ClientName {
  email: string
}

export interface CartItem {
  bookId: number
  title: string
  quantity: number
  price: number
  subtotal: number
}

export interface Cart {
  id?: number
  amount: number
  items: CartItem[]
}
