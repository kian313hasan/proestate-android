package com.proestate.app.test

import com.proestate.app.core.util.AppResult
import com.proestate.app.core.util.AppResult.Success
import com.proestate.app.core.util.AppResult.Error
import com.proestate.app.domain.model.*
import com.proestate.app.domain.repository.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

// ============================================================================
// Fake PreferencesRepository
// ============================================================================

class FakePreferencesRepository : PreferencesRepository {
    private val _activeOrgId = MutableStateFlow<String?>(null)
    private val _activeOrgName = MutableStateFlow<String?>(null)
    private val _activeUserRole = MutableStateFlow<UserRole?>(null)
    private val _activeCurrency = MutableStateFlow<String>("USD")

    override val activeOrganizationId = _activeOrgId.asStateFlow()
    override val activeOrganizationName = _activeOrgName.asStateFlow()
    override val activeUserRole = _activeUserRole.asStateFlow()
    override val activeCurrency = _activeCurrency.asStateFlow()

    override suspend fun saveActiveOrganization(
        orgId: String,
        orgName: String,
        role: UserRole,
        currency: String
    ) {
        _activeOrgId.value = orgId
        _activeOrgName.value = orgName
        _activeUserRole.value = role
        _activeCurrency.value = currency
    }

    override suspend fun clearActiveSession() {
        _activeOrgId.value = null
        _activeOrgName.value = null
        _activeUserRole.value = null
    }
}

// ============================================================================
// Fake AuthRepository
// ============================================================================

class FakeAuthRepository : AuthRepository {
    private var currentUserId: String? = null
    private var loggedIn = false
    private val organizations = mutableListOf<OrganizationMembership>()
    private var shouldFailSignIn = false
    private var shouldFailSignUp = false
    private var shouldFailSendReset = false
    private var shouldFailGetOrgs = false
    private var shouldFailCreateOrg = false
    private var createdOrg: Organization? = null
    private var getProfileResult: AppResult<UserProfile> = Success(UserProfile(
        id = "test-user-id",
        fullName = "Test User",
        phone = "+963999999999",
        preferredLocale = "en",
        fcmToken = null
    ))

    fun setLoggedIn(loggedIn: Boolean) {
        this.loggedIn = loggedIn
        if (!loggedIn) currentUserId = null
    }

    fun setCurrentUserId(userId: String?) {
        this.currentUserId = userId
    }

    fun addOrganization(membership: OrganizationMembership) {
        organizations.add(membership)
    }

    fun setShouldFailSignIn(fail: Boolean) { shouldFailSignIn = fail }
    fun setShouldFailSignUp(fail: Boolean) { shouldFailSignUp = fail }
    fun setShouldFailSendReset(fail: Boolean) { shouldFailSendReset = fail }
    fun setShouldFailGetOrgs(fail: Boolean) { shouldFailGetOrgs = fail }
    fun setShouldFailCreateOrg(fail: Boolean) { shouldFailCreateOrg = fail }
    fun setGetProfileResult(result: AppResult<UserProfile>) { getProfileResult = result }
    fun setCreatedOrg(org: Organization?) { createdOrg = org }

    override fun getCurrentUserId(): String? = currentUserId
    override fun isUserLoggedIn(): Boolean = loggedIn

    override suspend fun signIn(email: String, password: String): AppResult<Unit> {
        if (shouldFailSignIn) return Error("Invalid credentials")
        if (email.isBlank() || password.isBlank()) return Error("Enter credentials")
        loggedIn = true
        currentUserId = "test-user-id"
        return Success(Unit)
    }

    override suspend fun signUp(email: String, password: String, fullName: String): AppResult<Unit> {
        if (shouldFailSignUp) return Error("Registration failed")
        if (email.isBlank() || password.isBlank() || fullName.isBlank()) return Error("Fill all fields")
        loggedIn = true
        currentUserId = "test-user-id"
        return Success(Unit)
    }

    override suspend fun sendPasswordReset(email: String): AppResult<Unit> {
        if (shouldFailSendReset) return Error("Failed to send reset email")
        if (email.isBlank()) return Error("Enter email")
        return Success(Unit)
    }

    override suspend fun signOut(): AppResult<Unit> {
        loggedIn = false
        currentUserId = null
        return Success(Unit)
    }

    override suspend fun getUserProfile(): AppResult<UserProfile> = getProfileResult

    override suspend fun updateUserProfile(fullName: String, phone: String, preferredLocale: String): AppResult<UserProfile> {
        return Success(UserProfile(
            id = currentUserId ?: "test-user-id",
            fullName = fullName,
            phone = phone,
            preferredLocale = preferredLocale,
            fcmToken = null
        ))
    }

    override suspend fun getUserOrganizations(): AppResult<List<OrganizationMembership>> {
        if (shouldFailGetOrgs) return Error("Failed to load organizations")
        return Success(organizations.toList())
    }

    override suspend fun createOrganization(name: String, defaultCurrency: String): AppResult<Organization> {
        if (shouldFailCreateOrg) return Error("Failed to create organization")
        if (name.isBlank()) return Error("Organization name required")
        val org = createdOrg ?: Organization(
            id = "new-org-id",
            name = name,
            defaultCurrency = defaultCurrency,
            createdAt = Instant.now()
        )
        val membership = OrganizationMembership(
            id = "mem-1",
            organizationId = org.id,
            organizationName = org.name,
            defaultCurrency = org.defaultCurrency,
            userId = currentUserId ?: "test-user-id",
            role = UserRole.ORG_ADMIN,
            isActive = true
        )
        organizations.add(membership)
        return Success(org)
    }
}

// ============================================================================
// Fake PropertyRepository
// ============================================================================

class FakePropertyRepository : PropertyRepository {
    private val properties = ConcurrentHashMap<String, Property>()
    private val owners = ConcurrentHashMap<String, Owner>()
    private val units = ConcurrentHashMap<String, UnitItem>()
    private val propertyUnits = ConcurrentHashMap<String, MutableList<UnitItem>>()
    private var shouldFail = false
    private var errorMessage = "Repository error"

    fun setShouldFail(fail: Boolean, message: String = "Repository error") {
        shouldFail = fail
        errorMessage = message
    }

    fun addProperty(property: Property) { properties[property.id] = property }
    fun addOwner(owner: Owner) { owners[owner.id] = owner }
    fun addUnit(unit: UnitItem) {
        units[unit.id] = unit
        propertyUnits.getOrPut(unit.propertyId) { mutableListOf() }.add(unit)
    }
    fun clear() {
        properties.clear()
        owners.clear()
        units.clear()
        propertyUnits.clear()
    }

    override suspend fun getProperties(organizationId: String): AppResult<List<Property>> {
        if (shouldFail) return Error(errorMessage)
        return Success(properties.values.filter { it.organizationId == organizationId }.toList())
    }

    override suspend fun getOwners(organizationId: String): AppResult<List<Owner>> {
        if (shouldFail) return Error(errorMessage)
        return Success(owners.values.filter { it.organizationId == organizationId }.toList())
    }

    override suspend fun createOwner(organizationId: String, fullName: String, phone: String, nationalId: String): AppResult<Owner> {
        if (shouldFail) return Error(errorMessage)
        val owner = Owner(
            id = "owner-${owners.size + 1}",
            organizationId = organizationId,
            fullName = fullName,
            nationalId = nationalId,
            phone = phone,
            email = "",
            notes = ""
        )
        owners[owner.id] = owner
        return Success(owner)
    }

    override suspend fun createProperty(
        organizationId: String,
        ownerId: String,
        name: String,
        type: PropertyType,
        address: String,
        city: String
    ): AppResult<Property> {
        if (shouldFail) return Error(errorMessage)
        val property = Property(
            id = "prop-${properties.size + 1}",
            organizationId = organizationId,
            ownerId = ownerId,
            ownerName = owners[ownerId]?.fullName ?: "",
            name = name,
            propertyType = type,
            address = address,
            city = city,
            notes = "",
            totalUnitsCount = 0
        )
        properties[property.id] = property
        return Success(property)
    }

    override suspend fun updateProperty(
        propertyId: String,
        name: String,
        type: PropertyType,
        address: String,
        city: String
    ): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        properties[propertyId]?.let { existing ->
            properties[propertyId] = existing.copy(
                name = name,
                propertyType = type,
                address = address,
                city = city
            )
        }
        return Success(Unit)
    }

    override suspend fun getUnitsByProperty(organizationId: String, propertyId: String): AppResult<List<UnitItem>> {
        if (shouldFail) return Error(errorMessage)
        val result = propertyUnits[propertyId]?.filter { it.organizationId == organizationId } ?: emptyList()
        return Success(result.toList())
    }

    override suspend fun createUnit(
        organizationId: String,
        propertyId: String,
        unitNumber: String,
        unitType: UnitType,
        floor: Int,
        bedrooms: Int,
        bathrooms: Int,
        areaSqm: Double,
        rentAmount: BigDecimal
    ): AppResult<UnitItem> {
        if (shouldFail) return Error(errorMessage)
        val unit = UnitItem(
            id = "unit-${units.size + 1}",
            organizationId = organizationId,
            propertyId = propertyId,
            propertyName = properties[propertyId]?.name ?: "",
            unitNumber = unitNumber,
            unitType = unitType,
            floorNumber = floor,
            bedrooms = bedrooms,
            bathrooms = bathrooms,
            areaSqm = areaSqm,
            defaultRentAmount = rentAmount,
            operationalStatus = UnitOperationalStatus.AVAILABLE,
            computedOccupancyStatus = UnitOccupancyStatus.VACANT
        )
        units[unit.id] = unit
        propertyUnits.getOrPut(propertyId) { mutableListOf() }.add(unit)
        return Success(unit)
    }

    override suspend fun updateUnit(
        unitId: String,
        unitNumber: String,
        unitType: UnitType,
        floor: Int,
        bedrooms: Int,
        bathrooms: Int,
        areaSqm: Double,
        rentAmount: BigDecimal
    ): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        units[unitId]?.let { existing ->
            units[unitId] = existing.copy(
                unitNumber = unitNumber,
                unitType = unitType,
                floorNumber = floor,
                bedrooms = bedrooms,
                bathrooms = bathrooms,
                areaSqm = areaSqm,
                defaultRentAmount = rentAmount
            )
        }
        return Success(Unit)
    }

    override suspend fun updateUnitOperationalStatus(
        organizationId: String,
        unitId: String,
        status: UnitOperationalStatus
    ): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        units[unitId]?.let { existing ->
            units[unitId] = existing.copy(operationalStatus = status)
        }
        return Success(Unit)
    }

    override suspend fun updateOwner(
        organizationId: String,
        ownerId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Owner> {
        if (shouldFail) return Error(errorMessage)
        owners[ownerId]?.let { existing ->
            val updated = existing.copy(
                fullName = fullName,
                phone = phone,
                nationalId = nationalId
            )
            owners[ownerId] = updated
            return Success(updated)
        }
        return Error("Owner not found")
    }
}

// ============================================================================
// Fake LeaseRepository
// ============================================================================

class FakeLeaseRepository : LeaseRepository {
    private val leases = ConcurrentHashMap<String, Lease>()
    private val tenants = ConcurrentHashMap<String, Tenant>()
    private val installments = ConcurrentHashMap<String, RentInstallment>()
    private val leaseInstallments = ConcurrentHashMap<String, MutableList<RentInstallment>>()
    private var shouldFail = false
    private var errorMessage = "Repository error"
    private val terminationResults = mutableMapOf<String, LeaseTerminationResult>()

    fun setShouldFail(fail: Boolean, message: String = "Repository error") {
        shouldFail = fail
        errorMessage = message
    }

    fun addLease(lease: Lease) { leases[lease.id] = lease }
    fun addTenant(tenant: Tenant) { tenants[tenant.id] = tenant }
    fun addInstallment(inst: RentInstallment) {
        installments[inst.id] = inst
        leaseInstallments.getOrPut(inst.leaseId) { mutableListOf() }.add(inst)
    }
    fun setTerminationResult(leaseId: String, result: LeaseTerminationResult) {
        terminationResults[leaseId] = result
    }
    fun clear() {
        leases.clear()
        tenants.clear()
        installments.clear()
        leaseInstallments.clear()
        terminationResults.clear()
    }

    override suspend fun getLeases(organizationId: String): AppResult<List<Lease>> {
        if (shouldFail) return Error(errorMessage)
        return Success(leases.values.filter { it.organizationId == organizationId }.toList())
    }

    override suspend fun getTenants(organizationId: String): AppResult<List<Tenant>> {
        if (shouldFail) return Error(errorMessage)
        return Success(tenants.values.filter { it.organizationId == organizationId }.toList())
    }

    override suspend fun createTenant(
        organizationId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Tenant> {
        if (shouldFail) return Error(errorMessage)
        val tenant = Tenant(
            id = "tenant-${tenants.size + 1}",
            organizationId = organizationId,
            fullName = fullName,
            nationalId = nationalId,
            phone = phone,
            email = "",
            emergencyContact = ""
        )
        tenants[tenant.id] = tenant
        return Success(tenant)
    }

    override suspend fun updateTenant(
        organizationId: String,
        tenantId: String,
        fullName: String,
        phone: String,
        nationalId: String
    ): AppResult<Tenant> {
        if (shouldFail) return Error(errorMessage)
        tenants[tenantId]?.let { existing ->
            val updated = existing.copy(
                fullName = fullName,
                phone = phone,
                nationalId = nationalId
            )
            tenants[tenantId] = updated
            return Success(updated)
        }
        return Error("Tenant not found")
    }

    override suspend fun createAndActivateLease(
        organizationId: String,
        unitId: String,
        tenantId: String,
        leaseNumber: String,
        startDate: LocalDate,
        endDate: LocalDate,
        totalAmount: BigDecimal,
        securityDeposit: BigDecimal,
        currency: String,
        frequency: PaymentFrequency
    ): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        if (leaseNumber.isBlank()) return Error("Lease number required")
        val lease = Lease(
            id = "lease-${leases.size + 1}",
            organizationId = organizationId,
            unitId = unitId,
            unitNumber = "UNIT-$unitId",
            propertyName = "Property",
            tenantId = tenantId,
            tenantName = tenants[tenantId]?.fullName ?: "Tenant",
            leaseNumber = leaseNumber,
            startDate = startDate,
            endDate = endDate,
            effectiveEndDate = endDate,
            totalContractAmount = totalAmount,
            securityDeposit = securityDeposit,
            currencyCode = currency,
            paymentFrequency = frequency,
            status = LeaseStatus.ACTIVE
        )
        leases[lease.id] = lease

        // Generate installments
        generateInstallments(lease)

        return Success(Unit)
    }

    private fun generateInstallments(lease: Lease) {
        val frequencyMonths = when (lease.paymentFrequency) {
            PaymentFrequency.MONTHLY -> 1
            PaymentFrequency.QUARTERLY -> 3
            PaymentFrequency.YEARLY -> 12
        }

        var currentDate = lease.startDate
        var installmentNumber = 1
        val totalInstallments = ((lease.endDate.toEpochDay() - lease.startDate.toEpochDay()) / 30).toInt().coerceAtLeast(1)
        val amountPerInstallment = (lease.totalContractAmount / BigDecimal.valueOf(totalInstallments.toLong())).setScale(2, RoundingMode.HALF_UP)
        var remainder = lease.totalContractAmount - (amountPerInstallment * BigDecimal.valueOf((totalInstallments - 1).toLong()))

        while (currentDate.isBefore(lease.endDate) && installmentNumber <= totalInstallments) {
            val amount = if (installmentNumber == totalInstallments) remainder else amountPerInstallment
            val inst = RentInstallment(
                id = "inst-${installments.size + 1}",
                organizationId = lease.organizationId,
                leaseId = lease.id,
                leaseNumber = lease.leaseNumber,
                installmentNumber = installmentNumber,
                dueDate = currentDate,
                amountDue = amount,
                amountPaid = BigDecimal.ZERO,
                currencyCode = lease.currencyCode,
                status = InstallmentStatus.UNPAID
            )
            installments[inst.id] = inst
            leaseInstallments.getOrPut(lease.id) { mutableListOf() }.add(inst)

            currentDate = currentDate.plusMonths(frequencyMonths.toLong())
            installmentNumber++
        }
    }

    override suspend fun getInstallmentsByLease(organizationId: String, leaseId: String): AppResult<List<RentInstallment>> {
        if (shouldFail) return Error(errorMessage)
        val result = leaseInstallments[leaseId]?.filter { it.organizationId == organizationId }?.sortedBy { it.installmentNumber } ?: emptyList()
        return Success(result.toList())
    }

    override suspend fun terminateLease(leaseId: String, organizationId: String): AppResult<LeaseTerminationResult> {
        if (shouldFail) return Error(errorMessage)
        val result = terminationResults[leaseId] ?: LeaseTerminationResult(
            cancelledInstallments = 0,
            remainingInstallments = 0
        )
        leases[leaseId]?.let { existing ->
            leases[leaseId] = existing.copy(
                status = LeaseStatus.TERMINATED,
                effectiveEndDate = LocalDate.now()
            )
        }
        return Success(result)
    }
}

// ============================================================================
// Fake FinanceRepository
// ============================================================================

class FakeFinanceRepository : FinanceRepository {
    private val payments = ConcurrentHashMap<String, PaymentTransaction>()
    private val expenses = ConcurrentHashMap<String, Expense>()
    private val installments = ConcurrentHashMap<String, RentInstallment>()
    private val units = ConcurrentHashMap<String, UnitItem>()
    private var shouldFail = false
    private var errorMessage = "Repository error"
    private var voidPaymentShouldFail = false

    fun setShouldFail(fail: Boolean, message: String = "Repository error") {
        shouldFail = fail
        errorMessage = message
    }

    fun setVoidPaymentShouldFail(fail: Boolean) { voidPaymentShouldFail = fail }

    fun addPayment(payment: PaymentTransaction) { payments[payment.id] = payment }
    fun addExpense(expense: Expense) { expenses[expense.id] = expense }
    fun addInstallment(inst: RentInstallment) { installments[inst.id] = inst }
    fun addUnit(unit: UnitItem) { units[unit.id] = unit }
    fun clear() {
        payments.clear()
        expenses.clear()
        installments.clear()
        units.clear()
    }

    override suspend fun getPayments(organizationId: String): AppResult<List<PaymentTransaction>> {
        if (shouldFail) return Error(errorMessage)
        return Success(payments.values.filter { it.organizationId == organizationId }.toList())
    }

    override suspend fun getExpenses(organizationId: String): AppResult<List<Expense>> {
        if (shouldFail) return Error(errorMessage)
        return Success(expenses.values.filter { it.organizationId == organizationId }.toList())
    }

    override suspend fun getPendingInstallments(organizationId: String): AppResult<List<RentInstallment>> {
        if (shouldFail) return Error(errorMessage)
        val result = installments.values
            .filter { it.organizationId == organizationId }
            .filter { it.status in setOf(InstallmentStatus.UNPAID, InstallmentStatus.PARTIALLY_PAID, InstallmentStatus.OVERDUE) }
            .sortedBy { it.dueDate }
        return Success(result.toList())
    }

    override suspend fun getAllInstallments(
        organizationId: String,
        statusFilter: InstallmentStatus?,
        propertyIdFilter: String?,
        leaseIdFilter: String?
    ): AppResult<List<RentInstallment>> {
        if (shouldFail) return Error(errorMessage)
        var result = installments.values.filter { it.organizationId == organizationId }
        if (statusFilter != null) result = result.filter { it.uiStatus == statusFilter }
        if (leaseIdFilter != null) result = result.filter { it.leaseId == leaseIdFilter }
        // propertyIdFilter would need lease->unit->property join, skip for fake
        return Success(result.sortedBy { it.dueDate }.toList())
    }

    override suspend fun getUnits(organizationId: String): AppResult<List<UnitItem>> {
        if (shouldFail) return Error(errorMessage)
        return Success(units.values.filter { it.organizationId == organizationId }.toList())
    }

    override suspend fun recordRentPayment(
        organizationId: String,
        leaseId: String,
        installmentId: String,
        receiptNumber: String,
        amount: BigDecimal,
        paymentDate: LocalDate,
        paymentMethod: PaymentMethod,
        notes: String
    ): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        if (receiptNumber.isBlank()) return Error("Receipt number required")
        if (amount <= BigDecimal.ZERO) return Error("Invalid amount")

        val installment = installments[installmentId]
        if (installment == null) return Error("Installment not found")
        if (amount > installment.remainingBalance) return Error("OVERPAYMENT: Payment amount exceeds remaining balance")

        val payment = PaymentTransaction(
            id = "pay-${payments.size + 1}",
            organizationId = organizationId,
            leaseId = leaseId,
            installmentId = installmentId,
            receiptNumber = receiptNumber,
            amount = amount,
            paymentDate = paymentDate,
            paymentMethod = paymentMethod,
            notes = notes
        )
        payments[payment.id] = payment

        // Update installment
        val newAmountPaid = installment.amountPaid + amount
        val newStatus = when {
            newAmountPaid >= installment.amountDue -> InstallmentStatus.PAID
            newAmountPaid > BigDecimal.ZERO -> InstallmentStatus.PARTIALLY_PAID
            else -> installment.status
        }
        installments[installmentId] = installment.copy(
            amountPaid = newAmountPaid,
            status = newStatus
        )

        return Success(Unit)
    }

    override suspend fun recordExpense(
        organizationId: String,
        propertyId: String?,
        unitId: String?,
        category: ExpenseCategory,
        amount: BigDecimal,
        expenseDate: LocalDate,
        description: String
    ): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        if (amount <= BigDecimal.ZERO) return Error("Invalid amount")
        if (propertyId?.isBlank() == true) return Error("Property required")

        val expense = Expense(
            id = "exp-${expenses.size + 1}",
            organizationId = organizationId,
            propertyId = propertyId,
            propertyName = "",
            unitId = unitId,
            unitNumber = "",
            category = category,
            amount = amount,
            expenseDate = expenseDate,
            description = description
        )
        expenses[expense.id] = expense
        return Success(Unit)
    }

    override suspend fun voidPayment(
        organizationId: String,
        paymentId: String,
        voidReason: String
    ): AppResult<Unit> {
        if (shouldFail || voidPaymentShouldFail) return Error(errorMessage)
        payments[paymentId]?.let { payment ->
            if (payment.status == "VOIDED") return Error("ALREADY_VOIDED")
            payments[paymentId] = payment.copy(status = "VOIDED")

            // Reduce installment amount_paid
            installments[payment.installmentId]?.let { inst ->
                val newAmountPaid = (inst.amountPaid - payment.amount).max(BigDecimal.ZERO)
                val newStatus = when {
                    newAmountPaid >= inst.amountDue -> InstallmentStatus.PAID
                    newAmountPaid > BigDecimal.ZERO -> InstallmentStatus.PARTIALLY_PAID
                    else -> InstallmentStatus.UNPAID
                }
                installments[payment.installmentId] = inst.copy(
                    amountPaid = newAmountPaid,
                    status = newStatus
                )
            }
            return Success(Unit)
        }
        return Error("Payment not found")
    }
}

// ============================================================================
// Fake DashboardRepository
// ============================================================================

class FakeDashboardRepository : DashboardRepository {
    private var summary = DashboardSummary()
    private var shouldFail = false
    private var errorMessage = "Repository error"

    fun setSummary(summary: DashboardSummary) { this.summary = summary }
    fun setShouldFail(fail: Boolean, message: String = "Repository error") {
        shouldFail = fail
        errorMessage = message
    }

    override suspend fun getDashboardSummary(organizationId: String): AppResult<DashboardSummary> {
        if (shouldFail) return Error(errorMessage)
        return Success(summary)
    }
}

// ============================================================================
// Fake OperationsRepository
// ============================================================================

class FakeOperationsRepository : OperationsRepository {
    private val notifications = ConcurrentHashMap<String, AppNotification>()
    private val maintenanceRequests = ConcurrentHashMap<String, MaintenanceRequest>()
    private val auditLogs = ConcurrentHashMap<String, AuditLogItem>()
    private var shouldFail = false
    private var errorMessage = "Repository error"

    fun setShouldFail(fail: Boolean, message: String = "Repository error") {
        shouldFail = fail
        errorMessage = message
    }

    fun addNotification(notification: AppNotification) { notifications[notification.id] = notification }
    fun addMaintenanceRequest(request: MaintenanceRequest) { maintenanceRequests[request.id] = request }
    fun addAuditLog(log: AuditLogItem) { auditLogs[log.id] = log }
    fun clear() {
        notifications.clear()
        maintenanceRequests.clear()
        auditLogs.clear()
    }

    override suspend fun getNotifications(orgId: String): AppResult<List<AppNotification>> {
        if (shouldFail) return Error(errorMessage)
        return Success(notifications.values.filter { it.organizationId == orgId }.toList())
    }

    override suspend fun markNotificationAsRead(notificationId: String): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        notifications[notificationId]?.let { existing ->
            notifications[notificationId] = existing.copy(isRead = true)
            return Success(Unit)
        }
        return Error("Notification not found")
    }

    override suspend fun getMaintenanceRequests(orgId: String): AppResult<List<MaintenanceRequest>> {
        if (shouldFail) return Error(errorMessage)
        return Success(maintenanceRequests.values.filter { it.organizationId == orgId }.toList())
    }

    override suspend fun createMaintenanceRequest(
        orgId: String,
        unitId: String,
        tenantId: String?,
        title: String,
        description: String,
        priority: MaintenancePriority
    ): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        if (title.isBlank()) return Error("Title required")

        val request = MaintenanceRequest(
            id = "maint-${maintenanceRequests.size + 1}",
            organizationId = orgId,
            unitId = unitId,
            unitNumber = "UNIT-$unitId",
            propertyName = "Property",
            tenantId = tenantId,
            tenantName = null,
            title = title,
            description = description,
            priority = priority,
            status = MaintenanceStatus.OPEN,
            assignedTo = null,
            estimatedCost = BigDecimal.ZERO,
            actualCost = BigDecimal.ZERO,
            createdAt = Instant.now()
        )
        maintenanceRequests[request.id] = request
        return Success(Unit)
    }

    override suspend fun updateMaintenanceStatus(
        requestId: String,
        orgId: String,
        newStatus: MaintenanceStatus
    ): AppResult<Unit> {
        if (shouldFail) return Error(errorMessage)
        maintenanceRequests[requestId]?.let { existing ->
            if (existing.organizationId != orgId) return Error("Not found")
            maintenanceRequests[requestId] = existing.copy(status = newStatus)
            return Success(Unit)
        }
        return Error("Maintenance request not found")
    }

    override suspend fun getAuditLogs(orgId: String): AppResult<List<AuditLogItem>> {
        if (shouldFail) return Error(errorMessage)
        return Success(
            auditLogs.values
                .filter { it.organizationId == orgId }
                .sortedByDescending { it.createdAt }
        )
    }
}
