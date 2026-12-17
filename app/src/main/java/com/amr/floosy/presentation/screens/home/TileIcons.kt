package com.amr.floosy.presentation.screens.home

import com.amr.floosy.R

/**
 * أيقونات البلاطات المدمجة: الاسم المختصر المخزَّن في HomeTile.iconPath
 * يُترجم لمورد drawable، و0 يعني غير معروف (فيُرجع للافتراضي).
 */
object TileIcons {

    /** كل الأيقونات المتاحة للاختيار في حوارات الإضافة والتعديل. */
    val KEYS: List<String> = listOf(
        "ic_new_card",
        "ic_new_alahli",
        "ic_new_central",
        "ic_new_we",
        "ic_new_etisalat",
        "ic_new_vodafone",
        "ic_new_request",
        "ic_new_bell",
        "ic_new_grid",
        "ic_new_dots",
        "ic_new_add",
        "ic_new_edit",
        "ic_new_delete",
        "ic_new_save",
        "ic_new_settings"
    )

    /** اسم أيقونة → مورد؛ 0 لو مش أيقونة معروفة. */
    fun resFor(key: String?): Int = when (key?.trim()) {
        "ic_new_card" -> R.drawable.ic_new_card
        "ic_new_alahli" -> R.drawable.ic_new_alahli
        "ic_new_central" -> R.drawable.ic_new_central
        "ic_new_we" -> R.drawable.ic_new_we
        "ic_new_etisalat" -> R.drawable.ic_new_etisalat
        "ic_new_vodafone" -> R.drawable.ic_new_vodafone
        "ic_new_request" -> R.drawable.ic_new_request
        "ic_new_bell" -> R.drawable.ic_new_bell
        "ic_new_grid" -> R.drawable.ic_new_grid
        "ic_new_dots" -> R.drawable.ic_new_dots
        "ic_new_add" -> R.drawable.ic_new_add
        "ic_new_edit" -> R.drawable.ic_new_edit
        "ic_new_delete" -> R.drawable.ic_new_delete
        "ic_new_save" -> R.drawable.ic_new_save
        "ic_new_settings" -> R.drawable.ic_new_settings
        else -> 0
    }

    /** وصف عربي قصير للأيقونة لقارئ الشاشة. */
    fun labelFor(key: String?): String = when (key?.trim()) {
        "ic_new_card" -> "كارت"
        "ic_new_alahli" -> "الأهلي"
        "ic_new_central" -> "البنك المركزي"
        "ic_new_we" -> "WE"
        "ic_new_etisalat" -> "اتصالات"
        "ic_new_vodafone" -> "فودافون"
        "ic_new_request" -> "ريكوست"
        "ic_new_bell" -> "تنبيه"
        "ic_new_grid" -> "شبكة"
        "ic_new_dots" -> "نقاط"
        "ic_new_add" -> "إضافة"
        "ic_new_edit" -> "تعديل"
        "ic_new_delete" -> "حذف"
        "ic_new_save" -> "حفظ"
        "ic_new_settings" -> "إعدادات"
        else -> "افتراضي"
    }
}
