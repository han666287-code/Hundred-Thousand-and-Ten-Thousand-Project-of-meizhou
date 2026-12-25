import { request } from '../../services/request'

interface CartItem {
  id: number
  villageId: number
  productId: number
  productName: string | null
  quantity: number
  selected: boolean
  addedPrice: number | string | null
  currentPrice: number | string | null
  subtotal: number | string | null
  priceDifference: number | string | null
  priceChangeType: 'NONE' | 'INCREASED' | 'DECREASED'
  valid: boolean
  invalidReason: string | null
}

interface CartItemView extends CartItem {
  displayName: string
  currentPriceText: string
  addedPriceText: string
  priceChangeText: string
  priceChangeClass: string
  subtotalText: string
  subtotalCents: number
}

function nullableNumber(value: number | string | null): number | null {
  if (value === null) {
    return null
  }
  const number = Number(value)
  return Number.isFinite(number) ? number : null
}

function money(value: number | string | null): string {
  const number = nullableNumber(value)
  return number === null ? '--' : `¥${number.toFixed(2)}`
}

function moneyFromCents(cents: number): string {
  return `¥${(cents / 100).toFixed(2)}`
}

function toView(item: CartItem): CartItemView {
  const currentPrice = nullableNumber(item.currentPrice)
  const difference = nullableNumber(item.priceDifference)
  const joinedPrice = money(item.addedPrice)
  const latestPrice = money(item.currentPrice)
  let priceChangeText = `加入价 ${joinedPrice}，最新价 ${latestPrice}，价格未变化`
  let priceChangeClass = ''

  if (difference !== null && item.priceChangeType !== 'NONE') {
    const increased = item.priceChangeType === 'INCREASED'
    priceChangeText = [
      `加入价 ${joinedPrice}`,
      `最新价 ${latestPrice}`,
      `${increased ? '涨价' : '降价'} ${increased ? '+' : '-'}¥${Math.abs(difference).toFixed(2)}`,
    ].join('，')
    priceChangeClass = increased ? 'increased' : 'decreased'
  } else if (currentPrice === null) {
    priceChangeText = '价格待服务端复核'
  }

  const subtotal = nullableNumber(item.subtotal)
  return {
    ...item,
    displayName: item.productName || '商品不存在或已删除',
    currentPriceText: latestPrice,
    addedPriceText: joinedPrice,
    priceChangeText,
    priceChangeClass,
    subtotalText: money(item.subtotal),
    subtotalCents: subtotal === null ? 0 : Math.round(subtotal * 100),
  }
}

function cartState(rawItems: CartItem[]) {
  const items = rawItems.map(toView)
  const validItems = items.filter((item) => item.valid)
  const selectedValidItems = validItems.filter((item) => item.selected)
  const selectedIds = items.filter((item) => item.selected).map((item) => item.id)
  return {
    items,
    selectedIds,
    selectedDeleteText: selectedIds.length ? `删除已选 (${selectedIds.length})` : '删除已选',
    checkoutCount: selectedValidItems.length,
    checkoutTotalText: moneyFromCents(
      selectedValidItems.reduce((total, item) => total + item.subtotalCents, 0),
    ),
    hasValidItems: validItems.length > 0,
    allValidSelected: validItems.length > 0 && selectedValidItems.length === validItems.length,
  }
}

function errorMessage(error: unknown, fallback: string): string {
  if (typeof error === 'object' && error !== null && 'body' in error) {
    const body = (error as { body?: { message?: unknown } }).body
    if (body && typeof body.message === 'string' && body.message) {
      return body.message
    }
  }
  return fallback
}

Page({
  data: {
    villageId: 1,
    items: [] as CartItemView[],
    selectedIds: [] as number[],
    selectedDeleteText: '删除已选',
    checkoutCount: 0,
    checkoutTotalText: '¥0.00',
    hasValidItems: false,
    allValidSelected: false,
    loading: false,
    mutating: false,
    message: '',
  },
  async onShow() {
    await this.load()
  },
  async load() {
    this.setData({ loading: true, message: '' })
    try {
      const items = await request<CartItem[]>(`/cart?villageId=${this.data.villageId}`)
      this.setData(cartState(items))
    } catch (error) {
      this.setData({ message: errorMessage(error, '购物车加载失败，请稍后重试') })
    } finally {
      this.setData({ loading: false })
    }
  },
  async toggleItem(event: { currentTarget: { dataset: { id: number } } }) {
    const item = this.data.items.find((candidate) => candidate.id === Number(event.currentTarget.dataset.id))
    if (!item || this.data.mutating) {
      return
    }
    if (!item.valid && !item.selected) {
      wx.showToast({ title: '失效商品不可选择结算', icon: 'none' })
      return
    }
    await this.mutate(
      () => request(`/cart/${item.id}`, { method: 'PUT', data: { selected: !item.selected } }),
      '选择状态更新失败',
    )
  },
  async toggleAll() {
    if (!this.data.hasValidItems || this.data.mutating) {
      return
    }
    await this.mutate(
      () => request('/cart/selection', {
          method: 'PUT',
          data: { villageId: this.data.villageId, selected: !this.data.allValidSelected },
        }),
      '全选状态更新失败',
    )
  },
  async changeQuantity(event: { currentTarget: { dataset: { id: number; delta: number } } }) {
    const item = this.data.items.find((candidate) => candidate.id === Number(event.currentTarget.dataset.id))
    const quantity = item ? item.quantity + Number(event.currentTarget.dataset.delta) : 0
    if (!item || quantity < 1 || this.data.mutating) {
      return
    }
    await this.mutate(
      () => request(`/cart/${item.id}`, { method: 'PUT', data: { quantity } }),
      '数量更新失败',
    )
  },
  removeItem(event: { currentTarget: { dataset: { id: number } } }) {
    const item = this.data.items.find((candidate) => candidate.id === Number(event.currentTarget.dataset.id))
    if (!item || this.data.mutating) {
      return
    }
    wx.showModal({
      title: '删除购物车商品',
      content: `确定删除“${item.displayName}”？`,
      success: (result) => {
        if (result.confirm) {
          void this.removeItems([item.id])
        }
      },
    })
  },
  removeSelected() {
    if (!this.data.selectedIds.length || this.data.mutating) {
      return
    }
    wx.showModal({
      title: '删除已选商品',
      content: `确定删除已选的 ${this.data.selectedIds.length} 个购物车条目？`,
      success: (result) => {
        if (result.confirm) {
          void this.removeItems([...this.data.selectedIds])
        }
      },
    })
  },
  async removeItems(itemIds: number[]) {
    await this.mutate(
      () => request('/cart/batch-delete', { method: 'POST', data: { itemIds } }),
      '删除购物车商品失败',
    )
  },
  async mutate(operation: () => Promise<unknown>, fallbackMessage: string) {
    if (this.data.mutating) {
      return
    }
    this.setData({ mutating: true })
    try {
      await operation()
      await this.load()
    } catch (error) {
      wx.showToast({ title: errorMessage(error, fallbackMessage), icon: 'none' })
    } finally {
      this.setData({ mutating: false })
    }
  },
})
