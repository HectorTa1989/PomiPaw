import SwiftUI

#if POMIPAW_CI
@MainActor
final class PlusStore: ObservableObject {
    static let entitlement = "pomipaw_plus"
    static let productID = "pomipaw_plus_lifetime"
    @Published private(set) var unlocked = false
    @Published private(set) var price: String? = "$4.99"
    @Published private(set) var busy = false
    @Published var message: String?

    func refresh() {}
    func load() { price = "$4.99" }
    func buy() { unlocked = true }
    func restore() { message = "No Pomipaw Plus purchase found." }
}
#else
import Qonversion

@MainActor
final class PlusStore: NSObject, ObservableObject, Qonversion.DeferredPurchasesListener {
    static let entitlement = "pomipaw_plus"
    static let productID = "pomipaw_plus_lifetime"
    @Published private(set) var unlocked = false
    @Published private(set) var price: String?
    @Published private(set) var busy = false
    @Published var message: String?
    private var product: Qonversion.Product?
    private let sdk: Qonversion?
    private var revision = 0

    init(bundle: Bundle = .main) {
        let key = bundle.object(forInfoDictionaryKey: "QonversionProjectKey") as? String ?? ""
        if key.isEmpty || key.hasPrefix("$(") {
            sdk = nil
        } else {
            let config = Qonversion.Configuration(projectKey: key, launchMode: .subscriptionManagement)
            sdk = Qonversion.initWithConfig(config)
        }
        super.init()
        sdk?.setDeferredPurchasesListener(self)
    }

    nonisolated func deferredPurchaseCompleted(_ purchaseResult: Qonversion.PurchaseResult) {
        guard purchaseResult.isSuccessful else { return }
        Task { @MainActor [weak self] in
            self?.refresh()
        }
    }

    func refresh() {
        guard !busy else { return }
        revision += 1
        let request = revision
        sdk?.checkEntitlements { [weak self] entitlements, error in
            Task { @MainActor in
                guard let self, error == nil, self.revision == request else { return }
                self.unlocked = entitlements[Self.entitlement]?.isActive == true
            }
        }
    }

    func load() {
        guard !busy else { return }
        guard let sdk else { message = "The store is unavailable in this build."; return }
        busy = true
        message = nil
        sdk.products { [weak self] products, error in
            Task { @MainActor in
                guard let self else { return }
                self.busy = false
                let product = products[Self.productID]
                self.product = product
                self.price = product?.prettyPrice
                if error != nil || (self.price ?? "").isEmpty {
                    self.message = "Price unavailable. Check your connection and retry."
                }
            }
        }
    }

    func buy() {
        guard !busy, !unlocked, let product, let sdk else { return }
        revision += 1
        busy = true
        message = nil
        sdk.purchase(product) { [weak self] result in
            Task { @MainActor in
                guard let self else { return }
                self.busy = false
                if result.isCanceledByUser { return }
                if result.isPending { self.message = "Purchase pending store approval."; return }
                if result.isSuccessful, result.entitlements?[Self.entitlement]?.isActive == true {
                    self.unlocked = true
                } else {
                    self.message = "Access could not be confirmed. Try Restore purchases."
                }
            }
        }
    }

    func restore() {
        guard !busy else { return }
        guard let sdk else { message = "The store is unavailable in this build."; return }
        busy = true
        message = nil
        revision += 1
        sdk.restore { [weak self] entitlements, error in
            Task { @MainActor in
                guard let self else { return }
                self.busy = false
                if error != nil { self.message = "Restore failed. Check your connection and retry."; return }
                self.unlocked = entitlements[Self.entitlement]?.isActive == true
                if !self.unlocked { self.message = "No Pomipaw Plus purchase found." }
            }
        }
    }
}
#endif

