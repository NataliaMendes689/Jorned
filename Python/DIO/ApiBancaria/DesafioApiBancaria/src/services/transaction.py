from decimal import Decimal

from databases.interfaces import Record

from src.database import database
from src.exceptions import AccountNotFoundError, BusinessError
from src.models.account import accounts
from src.models.transaction import TransactionType, transactions
from src.schemas.transaction import TransactionIn


class TransactionService:
    async def read_all(self, account_id: int, limit: int, skip: int = 0) -> list[Record]:
        account = await database.fetch_one(accounts.select().where(accounts.c.id == account_id))
        if not account:
            raise AccountNotFoundError
        query = (
            transactions.select()
            .where(transactions.c.account_id == account_id)
            .order_by(transactions.c.id)
            .limit(limit)
            .offset(skip)
        )
        return await database.fetch_all(query)

    @database.transaction()
    async def create(self, transaction: TransactionIn) -> Record | None:
        account = await database.fetch_one(accounts.select().where(accounts.c.id == transaction.account_id))
        if not account:
            raise AccountNotFoundError

        amount = Decimal(str(transaction.amount))
        current = Decimal(str(account.balance))
        if transaction.type == TransactionType.WITHDRAWAL:
            balance = current - amount
            if balance < 0:
                raise BusinessError("Operation not carried out due to lack of balance")
        else:
            balance = current + amount

        transaction_id = await database.execute(
            transactions.insert().values(
                account_id=transaction.account_id, type=transaction.type, amount=transaction.amount
            )
        )
        await database.execute(accounts.update().where(accounts.c.id == transaction.account_id).values(balance=balance))
        return await database.fetch_one(transactions.select().where(transactions.c.id == transaction_id))
