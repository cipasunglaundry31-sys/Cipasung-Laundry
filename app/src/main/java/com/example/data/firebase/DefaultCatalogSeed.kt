package com.example.data.firebase

import com.example.data.model.InventoryKind
import com.example.data.model.ServiceCategory
import com.example.data.model.ServiceUnit

data class SeedServiceSpec(
    val docId: String,
    val name: String,
    val category: ServiceCategory,
    val unit: ServiceUnit,
    val price: Long,
    val estimateDuration: String,
    val iconKey: String,
    val expressItem: Boolean = false
)

data class SeedInventorySpec(
    val docId: String,
    val name: String,
    val kind: InventoryKind,
    val stockQty: Long,
    val unit: String,
    val minStock: Long
)

object DefaultCatalogSeed {

    val services: List<SeedServiceSpec> = listOf(
        // Laundry Kiloan (8 layanan)
        SeedServiceSpec("srv_cuci_kering", "Cuci Kering", ServiceCategory.KILOAN, ServiceUnit.KG, 5500L, "2 hari", "dry_cleaning"),
        SeedServiceSpec("srv_cuci_setrika", "Cuci Setrika", ServiceCategory.KILOAN, ServiceUnit.KG, 7000L, "2 hari", "iron"),
        SeedServiceSpec("srv_setrika_saja", "Setrika Saja", ServiceCategory.KILOAN, ServiceUnit.KG, 5000L, "1 hari", "steam"),
        SeedServiceSpec("srv_cuci_lipat", "Cuci Lipat", ServiceCategory.KILOAN, ServiceUnit.KG, 6000L, "2 hari", "fold"),
        SeedServiceSpec("srv_express_kiloan", "Express", ServiceCategory.KILOAN, ServiceUnit.KG, 12000L, "6 jam", "bolt", expressItem = true),
        SeedServiceSpec("srv_kiloan_selimut", "Laundry Selimut", ServiceCategory.KILOAN, ServiceUnit.KG, 9000L, "2 hari", "bed"),
        SeedServiceSpec("srv_kiloan_bedcover", "Laundry Bed Cover", ServiceCategory.KILOAN, ServiceUnit.KG, 10000L, "3 hari", "bedcover"),
        SeedServiceSpec("srv_kiloan_karpet", "Laundry Karpet", ServiceCategory.KILOAN, ServiceUnit.KG, 15000L, "3 hari", "carpet"),

        // Laundry Satuan (12 produk)
        SeedServiceSpec("srv_satuan_kemeja", "Kemeja", ServiceCategory.SATUAN, ServiceUnit.PCS, 8000L, "2 hari", "shirt"),
        SeedServiceSpec("srv_satuan_celana", "Celana", ServiceCategory.SATUAN, ServiceUnit.PCS, 9000L, "2 hari", "pants"),
        SeedServiceSpec("srv_satuan_jas", "Jas", ServiceCategory.SATUAN, ServiceUnit.PCS, 25000L, "3 hari", "suit"),
        SeedServiceSpec("srv_satuan_jaket", "Jaket", ServiceCategory.SATUAN, ServiceUnit.PCS, 18000L, "2 hari", "jacket"),
        SeedServiceSpec("srv_satuan_selimut", "Selimut", ServiceCategory.SATUAN, ServiceUnit.PCS, 20000L, "2 hari", "bed"),
        SeedServiceSpec("srv_satuan_sprei", "Sprei", ServiceCategory.SATUAN, ServiceUnit.PCS, 15000L, "2 hari", "sheet"),
        SeedServiceSpec("srv_satuan_bedcover", "Bed Cover", ServiceCategory.SATUAN, ServiceUnit.PCS, 25000L, "3 hari", "bedcover"),
        SeedServiceSpec("srv_satuan_boneka", "Boneka", ServiceCategory.SATUAN, ServiceUnit.PCS, 15000L, "3 hari", "doll"),
        SeedServiceSpec("srv_satuan_sepatu", "Sepatu", ServiceCategory.SATUAN, ServiceUnit.PCS, 30000L, "3 hari", "shoes"),
        SeedServiceSpec("srv_satuan_tas", "Tas", ServiceCategory.SATUAN, ServiceUnit.PCS, 28000L, "3 hari", "bag"),
        SeedServiceSpec("srv_satuan_gorden", "Gorden", ServiceCategory.SATUAN, ServiceUnit.PCS, 22000L, "3 hari", "curtain"),
        SeedServiceSpec("srv_satuan_karpet", "Karpet", ServiceCategory.SATUAN, ServiceUnit.PCS, 35000L, "4 hari", "carpet"),

        // Express khusus
        SeedServiceSpec("srv_express_satuan_kemeja", "Express Kemeja / Jas", ServiceCategory.EXPRESS, ServiceUnit.PCS, 15000L, "6 jam", "bolt", expressItem = true),
        SeedServiceSpec("srv_express_bedcover", "Express Bed Cover", ServiceCategory.EXPRESS, ServiceUnit.PCS, 35000L, "1 hari", "bolt", expressItem = true),

        // Layanan Tambahan
        SeedServiceSpec("srv_add_hanger", "Hanger + Cover Plastik", ServiceCategory.TAMBAHAN, ServiceUnit.PCS, 3000L, "Langsung", "hanger"),
        SeedServiceSpec("srv_add_pewangi", "Pewangi Ekstra Premium", ServiceCategory.TAMBAHAN, ServiceUnit.PCS, 4000L, "Langsung", "sparkle"),
        SeedServiceSpec("srv_add_noda", "Pembersih Noda Membandel", ServiceCategory.TAMBAHAN, ServiceUnit.PCS, 5000L, "1 hari", "clean"),
        SeedServiceSpec("srv_add_antar", "Antar-Jemput Kurir", ServiceCategory.TAMBAHAN, ServiceUnit.PCS, 10000L, "Sesuai jadwal", "delivery"),
        SeedServiceSpec("srv_add_vakum", "Packaging Vakum", ServiceCategory.TAMBAHAN, ServiceUnit.PCS, 7000L, "Langsung", "package")
    )

    val inventory: List<SeedInventorySpec> = listOf(
        SeedInventorySpec("inv_parfum_sakura", "Parfum Sakura", InventoryKind.PARFUM, 1500L, "ml", 250L),
        SeedInventorySpec("inv_parfum_lavender", "Parfum Lavender", InventoryKind.PARFUM, 1200L, "ml", 250L),
        SeedInventorySpec("inv_parfum_ocean", "Parfum Ocean Fresh", InventoryKind.PARFUM, 1000L, "ml", 250L),
        SeedInventorySpec("inv_parfum_vanilla", "Parfum Vanilla Musk", InventoryKind.PARFUM, 900L, "ml", 200L),
        SeedInventorySpec("inv_parfum_snappy", "Parfum Snappy", InventoryKind.PARFUM, 1400L, "ml", 250L),
        SeedInventorySpec("inv_deterjen", "Deterjen Cair Konsentrat", InventoryKind.BAHAN, 5000L, "ml", 1000L),
        SeedInventorySpec("inv_pelembut", "Pelembut Pakaian", InventoryKind.BAHAN, 3500L, "ml", 800L),
        SeedInventorySpec("inv_plastik", "Plastik Packing Laundry", InventoryKind.BAHAN, 250L, "pcs", 50L)
    )
}
