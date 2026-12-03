/** Cria um item do carrinho; o subtotal lê a quantidade atual, que muda ao remover unidades. */
async function createItem(name, price, quantity) {
  return {
    name,
    price,
    quantity,
    subtotal() {
      return this.price * this.quantity;
    },
  };
}

export default createItem;
