package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.BillRecord
import com.example.data.ShopProfile
import com.example.data.formatQty
import com.example.data.formatRupees
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object BillRenderer {

    fun renderBillPhotoBitmap(
        context: Context,
        shop: ShopProfile,
        ownerBitmap: Bitmap?,
        bill: BillRecord
    ): Bitmap {
        val width = 1080
        val headerHeight = 350
        val metaHeight = 148
        val tableHeaderHeight = 70
        val rowHeight = 76
        val itemsHeight = max(1, bill.items.size) * rowHeight
        val totalsHeight = 310
        val footerHeight = 120
        val totalHeight = headerHeight + metaHeight + tableHeaderHeight + itemsHeight + totalsHeight + footerHeight

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val tamilTypeface = ResourcesCompat.getFont(context, R.font.noto_sans_tamil) ?: Typeface.DEFAULT
        val boldTamil = Typeface.create(tamilTypeface, Typeface.BOLD)
        val outfitTypeface = ResourcesCompat.getFont(context, R.font.outfit) ?: Typeface.DEFAULT_BOLD
        val boldOutfit = Typeface.create(outfitTypeface, Typeface.BOLD)

        // Warm poster background
        canvas.drawColor(Color.parseColor("#FFFBF0"))

        // Outer golden border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            color = Color.parseColor("#FFD000")
        }
        canvas.drawRect(7f, 7f, width - 7f, totalHeight - 7f, borderPaint)

        // 1. Royal-blue flex poster header
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), headerHeight.toFloat(),
                intArrayOf(
                    Color.parseColor("#071B5E"),
                    Color.parseColor("#0D2B8E"),
                    Color.parseColor("#1A43BF")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(14f, 14f, width - 14f, headerHeight.toFloat(), headerPaint)

        // Festive gold & red ribbon bar at bottom of header
        val goldBarPaint = Paint().apply { color = Color.parseColor("#FFD000") }
        val redBarPaint = Paint().apply { color = Color.parseColor("#D61F26") }
        canvas.drawRect(14f, headerHeight - 18f, width - 14f, headerHeight - 6f, goldBarPaint)
        canvas.drawRect(14f, headerHeight - 6f, width - 14f, headerHeight.toFloat(), redBarPaint)

        // Owner circular photo on left side of header
        val avatarCx = 132f
        val avatarCy = 172f
        val avatarRadius = 86f
        val goldRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD000")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(avatarCx, avatarCy, avatarRadius + 8f, goldRingPaint)

        if (ownerBitmap != null) {
            val scaled = Bitmap.createScaledBitmap(
                ownerBitmap,
                (avatarRadius * 2).toInt(),
                (avatarRadius * 2).toInt(),
                true
            )
            val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
            canvas.save()
            canvas.translate(avatarCx - avatarRadius, avatarCy - avatarRadius)
            canvas.drawCircle(avatarRadius, avatarRadius, avatarRadius, photoPaint)
            canvas.restore()
            if (scaled !== ownerBitmap) scaled.recycle()
        } else {
            val placeholderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1A43BF") }
            canvas.drawCircle(avatarCx, avatarCy, avatarRadius, placeholderBg)
            val initialsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFD000")
                typeface = boldOutfit
                textSize = 54f
                textAlign = Paint.Align.CENTER
            }
            val initials = shop.ownerName.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "KM" }
            canvas.drawText(initials, avatarCx, avatarCy + 18f, initialsPaint)
        }

        // Golden Tamil Shop Name (wrapped cleanly)
        val textLeft = 248f
        val textMaxW = (width - textLeft - 36f).toInt()
        val shopNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD000")
            typeface = boldTamil
            textSize = 42f
        }
        val shopLayout = StaticLayout.Builder
            .obtain(shop.shopName, 0, shop.shopName.length, shopNamePaint, textMaxW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(textLeft, 44f)
        shopLayout.draw(canvas)
        canvas.restore()

        val afterShopY = 44f + shopLayout.height + 14f

        // Address & Phone
        val whiteInfoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = boldTamil
            textSize = 26f
        }
        canvas.drawText("📍 ${shop.address}", textLeft, afterShopY + 24f, whiteInfoPaint)
        val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE87A")
            typeface = boldOutfit
            textSize = 28f
        }
        canvas.drawText("📞 ${shop.phone}", textLeft, afterShopY + 62f, phonePaint)

        // Gold Owner Nameplate Pill
        val nameplateText = "உரிமையாளர்: ${shop.ownerName}"
        val nameplateTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D1530")
            typeface = boldTamil
            textSize = 24f
        }
        val npWidth = nameplateTextPaint.measureText(nameplateText) + 44f
        val npRect = RectF(textLeft, afterShopY + 80f, minOf(textLeft + npWidth, width - 32f), afterShopY + 126f)
        canvas.drawRoundRect(npRect, 23f, 23f, goldBarPaint)
        canvas.drawText(nameplateText, npRect.left + 22f, npRect.top + 32f, nameplateTextPaint)

        // 2. Bill Meta Strip (Bill #, Date, Customer Mobile — NO Customer Name!)
        var curY = headerHeight.toFloat() + 18f
        val metaRect = RectF(36f, curY, width - 36f, curY + 112f)
        val metaCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val metaStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#0D2B8E")
        }
        canvas.drawRoundRect(metaRect, 18f, 18f, metaCardPaint)
        canvas.drawRoundRect(metaRect, 18f, 18f, metaStrokePaint)

        val metaLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5578")
            typeface = boldOutfit
            textSize = 22f
        }
        val metaValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D1530")
            typeface = boldOutfit
            textSize = 30f
        }
        canvas.drawText("BILL NO", 64f, curY + 42f, metaLabelPaint)
        canvas.drawText("#${bill.billNumber}", 64f, curY + 84f, metaValPaint.apply { color = Color.parseColor("#D61F26") })

        canvas.drawText("DATE", 330f, curY + 42f, metaLabelPaint)
        canvas.drawText(bill.billDate, 330f, curY + 84f, metaValPaint.apply { color = Color.parseColor("#0D2B8E") })

        canvas.drawText("CUSTOMER MOBILE", 650f, curY + 42f, metaLabelPaint)
        canvas.drawText(bill.customerMobile, 650f, curY + 84f, metaValPaint.apply { color = Color.parseColor("#0E9F54") })

        // 3. Items Table Header
        curY += 130f
        val tableHeadRect = RectF(36f, curY, width - 36f, curY + tableHeaderHeight)
        val tableHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D2B8E") }
        canvas.drawRoundRect(tableHeadRect, 14f, 14f, tableHeadPaint)

        val colHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD000")
            typeface = boldOutfit
            textSize = 24f
        }
        canvas.drawText("MATERIAL", 60f, curY + 44f, colHeadPaint)
        canvas.drawText("QTY & UNIT", 490f, curY + 44f, colHeadPaint)
        canvas.drawText("RATE", 730f, curY + 44f, colHeadPaint)
        colHeadPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("AMOUNT", width - 60f, curY + 44f, colHeadPaint)

        curY += tableHeaderHeight

        // 4. Item Rows
        val rowBgEven = Paint().apply { color = Color.WHITE }
        val rowBgOdd = Paint().apply { color = Color.parseColor("#FFF5DB") }
        val dividerPaint = Paint().apply { color = Color.parseColor("#E6C86E"); strokeWidth = 2f }
        val itemNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D1530")
            typeface = boldTamil
            textSize = 26f
        }
        val itemValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D1530")
            typeface = boldOutfit
            textSize = 25f
        }
        val itemAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D2B8E")
            typeface = boldOutfit
            textSize = 26f
            textAlign = Paint.Align.RIGHT
        }

        bill.items.forEachIndexed { idx, line ->
            val rPaint = if (idx % 2 == 0) rowBgEven else rowBgOdd
            canvas.drawRect(36f, curY, width - 36f, curY + rowHeight, rPaint)
            canvas.drawLine(36f, curY + rowHeight, width - 36f, curY + rowHeight, dividerPaint)

            val matText = if (line.materialName.length > 24) line.materialName.take(22) + "…" else line.materialName
            canvas.drawText(matText, 60f, curY + 48f, itemNamePaint)
            canvas.drawText("${formatQty(line.quantity)} ${line.unit}", 490f, curY + 48f, itemValPaint)
            canvas.drawText(formatRupees(line.unitPrice), 730f, curY + 48f, itemValPaint)
            canvas.drawText(formatRupees(line.lineTotal), width - 60f, curY + 48f, itemAmountPaint)
            curY += rowHeight
        }

        // 5. Totals Card
        curY += 22f
        val totalsRect = RectF(36f, curY, width - 36f, curY + 266f)
        canvas.drawRoundRect(totalsRect, 20f, 20f, metaCardPaint)
        canvas.drawRoundRect(totalsRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#FFD000")
        })

        val leftLabelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5578")
            typeface = boldOutfit
            textSize = 25f
        }
        val rightValP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D1530")
            typeface = boldOutfit
            textSize = 26f
            textAlign = Paint.Align.RIGHT
        }

        var ty = curY + 42f
        canvas.drawText("Subtotal", 68f, ty, leftLabelP)
        canvas.drawText(formatRupees(bill.subtotal), width - 68f, ty, rightValP)
        ty += 38f

        if (bill.discount > 0.0) {
            canvas.drawText("Discount (-)", 68f, ty, leftLabelP)
            canvas.drawText("- ${formatRupees(bill.discount)}", width - 68f, ty, rightValP.apply { color = Color.parseColor("#0E9F54") })
            rightValP.color = Color.parseColor("#0D1530")
            ty += 38f
        }
        if (bill.transportCharge > 0.0) {
            canvas.drawText("Transport Charge (+)", 68f, ty, leftLabelP)
            canvas.drawText("+ ${formatRupees(bill.transportCharge)}", width - 68f, ty, rightValP)
            ty += 38f
        }

        // Grand Total Highlight Strip
        val gtRect = RectF(56f, curY + 132f, width - 56f, curY + 196f)
        canvas.drawRoundRect(gtRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0D2B8E") })
        val gtLabelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD000")
            typeface = boldOutfit
            textSize = 32f
        }
        val gtValP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFD000")
            typeface = boldOutfit
            textSize = 36f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("GRAND TOTAL", 80f, curY + 176f, gtLabelP)
        canvas.drawText(formatRupees(bill.grandTotal), width - 80f, curY + 177f, gtValP)

        // Paid & Credit Balance Row
        val paidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E9F54")
            typeface = boldOutfit
            textSize = 27f
        }
        val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (bill.creditBalance > 0.0) Color.parseColor("#D61F26") else Color.parseColor("#0E9F54")
            typeface = boldOutfit
            textSize = 27f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Paid: ${formatRupees(bill.paidAmount)}", 68f, curY + 240f, paidPaint)
        canvas.drawText("Credit Balance: ${formatRupees(bill.creditBalance)}", width - 68f, curY + 240f, creditPaint)

        // 6. Festive Footer
        val footerY = totalHeight - 54f
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D2B8E")
            typeface = boldTamil
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("நன்றி! மீண்டும் வருக!  •  Thank you for your business!", width / 2f, footerY, footerPaint)

        return bitmap
    }

    fun shareBillPhotoToWhatsApp(
        context: Context,
        bitmap: Bitmap,
        billNumber: Long,
        customerMobile: String
    ): Boolean {
        return try {
            val cacheDir = File(context.cacheDir, "bills").apply { mkdirs() }
            val photoFile = File(cacheDir, "Kamaraj_Bill_${billNumber}.png")
            FileOutputStream(photoFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            val pm = context.packageManager
            val waPkg = when {
                isPackageInstalled(pm, "com.whatsapp") -> "com.whatsapp"
                isPackageInstalled(pm, "com.whatsapp.w4b") -> "com.whatsapp.w4b"
                else -> null
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Bill #$billNumber - ${formatMobileDisplay(customerMobile)}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (waPkg != null) {
                    setPackage(waPkg)
                    putExtra("jid", "91${customerMobile}@s.whatsapp.net")
                }
            }

            if (waPkg != null) {
                try {
                    context.startActivity(shareIntent)
                    return true
                } catch (_: Exception) {
                    // Fall back to chooser below
                }
            }

            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Bill #$billNumber - Customer: $customerMobile")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(fallbackIntent, "Send Bill Photo"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun saveBillPhotoToGallery(
        context: Context,
        bitmap: Bitmap,
        billNumber: Long
    ): Boolean {
        return try {
            val fileName = "Kamaraj_Bill_${billNumber}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KamarajBills")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "KamarajBills").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun openCustomerWhatsAppChat(context: Context, customerMobile: String): Boolean {
        return try {
            val uri = Uri.parse("https://wa.me/91$customerMobile")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun printBill(
        context: Context,
        shop: ShopProfile,
        ownerBitmap: Bitmap?,
        bill: BillRecord
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Kamaraj_Bill_${bill.billNumber}"
        val adapter = object : PrintDocumentAdapter() {
            private var renderedBitmap: Bitmap? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                renderedBitmap = renderBillPhotoBitmap(context, shop, ownerBitmap, bill)
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val bmp = renderedBitmap ?: renderBillPhotoBitmap(context, shop, ownerBitmap, bill)
                val pdf = PdfDocument()
                try {
                    // Standard A4 point dimensions (595 x 842)
                    val pageWidth = 595
                    val pageHeight = 842
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                    val page = pdf.startPage(pageInfo)

                    val margin = 20f
                    val availW = pageWidth - margin * 2
                    val availH = pageHeight - margin * 2
                    val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                    val dstW = bmp.width * scale
                    val dstH = bmp.height * scale
                    val left = (pageWidth - dstW) / 2f
                    val top = margin
                    val srcRect = Rect(0, 0, bmp.width, bmp.height)
                    val dstRect = RectF(left, top, left + dstW, top + dstH)
                    page.canvas.drawColor(Color.WHITE)
                    page.canvas.drawBitmap(bmp, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))

                    pdf.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                } finally {
                    pdf.close()
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun isPackageInstalled(pm: android.content.pm.PackageManager, pkg: String): Boolean {
        return try {
            pm.getPackageInfo(pkg, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun formatMobileDisplay(mobile: String): String {
        return if (mobile.length == 10) "${mobile.substring(0, 5)} ${mobile.substring(5)}" else mobile
    }
}
