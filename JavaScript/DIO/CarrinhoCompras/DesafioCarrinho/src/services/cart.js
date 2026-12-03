/** Casos de uso do carrinho, que é um array de itens criados por createItem. */

async function addItem(userCart, item) {
  const existente = userCart.find((p) => p.name === item.name);
  if (existente) {
    existente.quantity += item.quantity;
    return;
  }
  userCart.push(item);
}

async function deleteItem(userCart, name) {
  const index = userCart.findIndex((item) => item.name === name);
  if (index !== -1) {
    userCart.splice(index, 1);
  }
}

async function removeItem(userCart, item) {
  const indexFound = userCart.findIndex((p) => p.name === item.name);

  if (indexFound === -1) {
    console.log("Item não encontrado");
    return;
  }

  if (userCart[indexFound].quantity > 1) {
    userCart[indexFound].quantity -= 1;
    return;
  }

  userCart.splice(indexFound, 1);
}

async function displayCart(userCart) {
  console.log("\nItens do carrinho:");
  userCart.forEach((item, index) => {
    console.log(
      `${index + 1}. ${item.name} - R$ ${item.price.toFixed(2)} | ${item.quantity}x | Subtotal = R$ ${item.subtotal().toFixed(2)}`
    );
  });
}

async function calculateTotal(userCart) {
  const result = userCart.reduce((total, item) => total + item.subtotal(), 0);
  console.log(`\n🎁 Total: R$ ${result.toFixed(2)}`);
  return result;
}

export { addItem, calculateTotal, deleteItem, removeItem, displayCart };
