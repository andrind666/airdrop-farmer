package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.airdropfarmer.app.data.local.AirdropFarmerDatabase
import com.airdropfarmer.app.data.local.CampaignStatus
import com.airdropfarmer.app.data.local.EligibilityStatus
import com.airdropfarmer.app.data.local.ExpenseCategory
import com.airdropfarmer.app.data.local.RiskStatus
import com.airdropfarmer.app.data.local.ScheduleFrequency
import com.airdropfarmer.app.data.local.TaskMethod
import com.airdropfarmer.app.data.local.TaskStatus
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.AirdropReward
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.data.local.entity.FarmingExpense
import com.airdropfarmer.app.data.local.entity.FarmingTask
import com.airdropfarmer.app.data.local.entity.WalletMetadata
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AirdropDatabaseTest {

    private lateinit var db: AirdropFarmerDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AirdropFarmerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `insert and cascade delete airdrop project with linked records`() = runTest {
        val projectId = db.airdropProjectDao().insert(
            AirdropProject(
                name = "Test L2",
                blockchain = "Ethereum",
                category = "Layer 2",
                campaignStatus = CampaignStatus.ACTIVE,
                riskStatus = RiskStatus.LOW,
                isFollowed = true,
                isActiveFarming = true
            )
        )

        db.farmingTaskDao().insert(
            FarmingTask(
                projectId = projectId,
                title = "Bridge ETH",
                instructions = "Bridge a small test amount",
                method = TaskMethod.ASSISTED,
                status = TaskStatus.PENDING
            )
        )

        db.checkInScheduleDao().insert(
            CheckInSchedule(
                projectId = projectId,
                title = "Daily Ping",
                frequency = ScheduleFrequency.DAILY
            )
        )

        db.airdropRewardDao().insert(
            AirdropReward(
                projectId = projectId,
                eligibilityStatus = EligibilityStatus.ELIGIBLE,
                tokenSymbol = "TL2",
                allocationAmount = 100.0,
                estimatedUsdValue = 250.0
            )
        )

        db.farmingExpenseDao().insert(
            FarmingExpense(
                projectId = projectId,
                category = ExpenseCategory.GAS,
                amountUsd = 15.0
            )
        )

        db.walletMetadataDao().insert(
            WalletMetadata(label = "Watch Only", publicAddress = "0xABC...123", primaryChain = "Ethereum")
        )

        assertEquals(1, db.airdropProjectDao().observeAll().first().size)
        assertEquals(1, db.farmingTaskDao().observeAll().first().size)
        assertEquals(1, db.checkInScheduleDao().observeAll().first().size)
        assertEquals(1, db.airdropRewardDao().observeAll().first().size)
        assertEquals(1, db.farmingExpenseDao().observeAll().first().size)
        assertEquals(1, db.walletMetadataDao().observeAll().first().size)

        val stored = db.airdropProjectDao().getById(projectId)!!
        db.airdropProjectDao().delete(stored)

        // Linked entities cascade delete properly
        assertEquals(0, db.airdropProjectDao().observeAll().first().size)
        assertEquals(0, db.farmingTaskDao().observeAll().first().size)
        assertEquals(0, db.checkInScheduleDao().observeAll().first().size)
        assertEquals(0, db.airdropRewardDao().observeAll().first().size)
        assertEquals(0, db.farmingExpenseDao().observeAll().first().size)
        // Wallet metadata stays independent
        assertEquals(1, db.walletMetadataDao().observeAll().first().size)
    }
}
