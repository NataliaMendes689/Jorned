import * as cartService from "./services/cart.js";
import createItem from "./services/item.js";

const myCart = [];

console.log("Bem-vindo(a) ao seu carrinho de compras!");

const item1 = await createItem("Fone sem fio", 199.9, 1);
const item2 = await createItem("Caneca térmica", 79.0, 3);
const item3 = await createItem("Camiseta algodão", 59.9, 2);

await cartService.addItem(myCart, item1);
await cartService.addItem(myCart, item2);
await cartService.addItem(myCart, item3);

// remove uma unidade da caneca (3 → 2) e exclui a camiseta inteira
await cartService.removeItem(myCart, item2);
await cartService.deleteItem(myCart, item3.name);

await cartService.displayCart(myCart);
await cartService.calculateTotal(myCart);
