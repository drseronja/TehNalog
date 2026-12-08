package com.tehnalog.app.data.db

import androidx.room.TypeConverter
import com.tehnalog.app.data.model.Billing
import com.tehnalog.app.data.model.Category
import com.tehnalog.app.data.model.Currency
import com.tehnalog.app.data.model.OrderStatus
import com.tehnalog.app.data.model.OrderType
import com.tehnalog.app.data.model.Priority
import com.tehnalog.app.data.model.enumOrDefault

class Converters {
    @TypeConverter fun statusToDb(v: OrderStatus): String = v.name
    @TypeConverter fun statusFromDb(v: String?): OrderStatus = enumOrDefault(v, OrderStatus.NOT_STARTED)

    @TypeConverter fun typeToDb(v: OrderType): String = v.name
    @TypeConverter fun typeFromDb(v: String?): OrderType = enumOrDefault(v, OrderType.FIELD_WORK)

    @TypeConverter fun categoryToDb(v: Category): String = v.name
    @TypeConverter fun categoryFromDb(v: String?): Category = enumOrDefault(v, Category.OTHER)

    @TypeConverter fun priorityToDb(v: Priority): String = v.name
    @TypeConverter fun priorityFromDb(v: String?): Priority = enumOrDefault(v, Priority.NORMAL)

    @TypeConverter fun billingToDb(v: Billing): String = v.name
    @TypeConverter fun billingFromDb(v: String?): Billing = enumOrDefault(v, Billing.UNDEFINED)

    @TypeConverter fun currencyToDb(v: Currency): String = v.name
    @TypeConverter fun currencyFromDb(v: String?): Currency = enumOrDefault(v, Currency.BAM)
}
