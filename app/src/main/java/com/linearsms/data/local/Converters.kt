package com.linearsms.data.local

import androidx.room.TypeConverter
import com.linearsms.data.model.MessageStatus
import com.linearsms.data.model.RuleType
import com.linearsms.data.model.SmsCategory

class Converters {
    @TypeConverter
    fun fromSmsCategory(category: SmsCategory): String = category.name

    @TypeConverter
    fun toSmsCategory(value: String): SmsCategory = runCatching {
        SmsCategory.valueOf(value)
    }.getOrDefault(SmsCategory.BUSINESS)

    @TypeConverter
    fun fromRuleType(type: RuleType): String = type.name

    @TypeConverter
    fun toRuleType(value: String): RuleType = runCatching {
        RuleType.valueOf(value)
    }.getOrDefault(RuleType.KEYWORD_ONLY)

    @TypeConverter
    fun fromMessageStatus(status: MessageStatus): String = status.name

    @TypeConverter
    fun toMessageStatus(value: String): MessageStatus = runCatching {
        MessageStatus.valueOf(value)
    }.getOrDefault(MessageStatus.SENT)
}
