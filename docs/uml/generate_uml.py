#!/usr/bin/env python3
"""Generates the UML class diagrams (Graphviz DOT -> PNG/SVG/PDF) for ParcelHub.

Usage:  python3 generate_uml.py   (needs the Graphviz 'dot' command)
Produces ParcelHub_UML_overview.{dot,png,svg,pdf} and one diagram per design pattern in ./patterns/.
"""
import os
import subprocess

HERE = os.path.dirname(os.path.abspath(__file__))

# name: (stereotype or "", [attributes], [operations])
C = {
    # ---------------- Singleton
    "DataStore": ("Singleton", ["-instance : DataStore {static}", "-users, shipments, pickups, ...", "-now : LocalDateTime"],
                  ["+getInstance() : DataStore {static}", "-DataStore()", "+nextId(prefix) : String", "+audit(actor, action, result)"]),
    # ---------------- Factory Method
    "User": ("abstract", ["-username, password, email, phone"],
             ["#createNotificationChannel() : NotificationChannel {abstract}", "+notify(subject, message)", "+getRole() : Role", "+can(Permission) : boolean"]),
    "Merchant": ("", [], ["#createNotificationChannel()"]),
    "Customer": ("", [], ["#createNotificationChannel()"]),
    "DispatchStaff": ("", [], ["#createNotificationChannel()"]),
    "Administrator": ("", [], ["#createNotificationChannel()"]),
    "NotificationChannel": ("interface", [], ["+getName() : String", "+send(...)"]),
    "EmailChannel": ("", [], []),
    "SmsChannel": ("", [], []),
    "DashboardChannel": ("", [], []),
    # ---------------- Abstract Factory
    "CarrierFactory": ("interface", [], ["+createServiceCatalog() : ServiceCatalog", "+createRateCalculator() : RateCalculator",
                                         "+createTrackingFeed() : CarrierTrackingFeed", "+createLabelRenderer() : LabelRenderer"]),
    "FastExFactory": ("", [], []),
    "SwiftPostFactory": ("", [], []),
    "EcoShipFactory": ("", [], []),
    "Carrier": ("", ["-catalog : ServiceCatalog", "-rateCalculator : RateCalculator", "-trackingFeed : CarrierTrackingFeed"],
                ["+Carrier(CarrierFactory)", "+createDefaultLabelRenderer()"]),
    "ServiceCatalog": ("interface", [], ["+getServices() : List", "+serves(city) : boolean", "+getPickupParcelCapacityPerSlot()", "+getLiabilityCap()"]),
    "RateCalculator": ("interface", [], ["+calculate(service, request) : double", "+estimateDays(...) : int"]),
    "FastExCatalog": ("", [], []), "SwiftPostCatalog": ("", [], []), "EcoShipCatalog": ("", [], []),
    "FastExRateCalculator": ("", [], []), "SwiftPostRateCalculator": ("", [], []), "EcoShipRateCalculator": ("", [], []),
    # ---------------- Adapter
    "CarrierTrackingFeed": ("interface", [], ["+registerShipment(...)", "+releaseNextEvent(trackingNo) : boolean", "+fetchEvents(trackingNo) : List<TrackingEvent>"]),
    "FastExTrackingAdapter": ("", ["-api : FastExLegacyApi"], ["+fetchEvents(...)  // parses CSV"]),
    "SwiftPostTrackingAdapter": ("", ["-service : SwiftPostXmlService"], ["+fetchEvents(...)  // parses XML"]),
    "EcoShipTrackingAdapter": ("", ["-client : EcoShipRestClient"], ["+fetchEvents(...)  // reads JSON maps"]),
    "FastExLegacyApi": ("", [], ["+createConsignment(awb, ...)", "+simulateScan(awb)", "+pullCsv(awb) : String"]),
    "SwiftPostXmlService": ("", [], ["+registerItem(barcode, ...)", "+advance(barcode)", "+trackXml(barcode) : String"]),
    "EcoShipRestClient": ("", [], ["+postShipment(Map)", "+tick(ref)", "+getTimeline(ref) : List<Map>"]),
    "TrackingSyncService": ("", [], ["+sync(shipment, advance) : List<TrackingEvent>", "+reportException(...)"]),
    # ---------------- Bridge
    "Label": ("abstract", ["#renderer : LabelRenderer"], ["+render() : String {abstract}", "+setRenderer(LabelRenderer)"]),
    "ShippingLabel": ("", ["-shipment : Shipment"], ["+render()"]),
    "ReturnLabel": ("", ["-request : ReturnRequest"], ["+render()"]),
    "LabelRenderer": ("interface", [], ["+begin(title, color)", "+section(heading)", "+field(name, value)", "+barcode(code)", "+end() : String"]),
    "PlainTextLabelRenderer": ("", [], []), "HtmlLabelRenderer": ("", [], []), "ZplLabelRenderer": ("", [], []),
    # ---------------- Composite + Prototype
    "Prototype": ("interface", [], ["+copy() : T"]),
    "ShipmentItem": ("interface", [], ["+getWeightKg() : double", "+getVolumeCm3() : double", "+getDeclaredValue() : double",
                                       "+countParcels() : int", "+getChildren() : List", "+copy() : ShipmentItem"]),
    "Parcel": ("", ["-contents, category, L, W, H, weightKg, declaredValue"], ["+copy()"]),
    "ParcelBundle": ("", ["-children : List<ShipmentItem>"], ["+add(ShipmentItem)", "+remove(ShipmentItem)", "+copy()  // deep"]),
    "ShipmentTemplateRegistry": ("", ["-prototypes : Map<String, Shipment>"], ["+save(owner, name, Shipment)", "+create(owner, name) : Shipment"]),
    # ---------------- Builder
    "ShipmentBuilder": ("", ["-sender, recipient : Address", "-items : List<ShipmentItem>", "-quote : Quote", "-reference, instructions"],
                        ["+from(Address) : ShipmentBuilder", "+to(Address) : ShipmentBuilder", "+addItem(ShipmentItem)", "+withQuote(Quote)",
                         "+validate() : List<String>", "+build() : Shipment"]),
    "Shipment": ("", ["-state : ShipmentState", "-contents : ShipmentItem", "-quote : Quote", "-observers : List<ShipmentObserver>", "-events : List<TrackingEvent>"],
                 ["~Shipment(ShipmentBuilder, ShipmentItem)", "+copy() : Shipment", "+copyAsReturn() : Shipment", "+generateLabel()",
                  "+schedulePickup(id)", "+applyTrackingEvent(e)", "+transitionTo(state, reason, e)", "+attach(ShipmentObserver)"]),
    # ---------------- Decorator
    "Quote": ("interface", [], ["+getCost() : double", "+getBaseCost() : double", "+getEstimatedDays() : int", "+getBreakdown() : List"]),
    "BaseQuote": ("", ["-carrier, service, cost, days"], []),
    "QuoteDecorator": ("abstract", ["#wrapped : Quote"], ["+getCost()  // delegates"]),
    "InsuranceDecorator": ("", ["-declaredValue"], ["+getCost()", "+getInsuredValue()"]),
    "SignatureDecorator": ("", [], ["+getCost()"]),
    "FragileHandlingDecorator": ("", [], ["+getCost()"]),
    "SaturdayDeliveryDecorator": ("", [], ["+getCost()"]),
    # ---------------- Strategy
    "QuoteSelectionStrategy": ("interface", [], ["+rank(List<Quote>) : List<Quote>"]),
    "CheapestFirstStrategy": ("", [], []), "FastestFirstStrategy": ("", [], []), "BestValueStrategy": ("", [], ["+score(q, minCost, minDays)"]),
    "RateComparisonService": ("", ["-carriers : List<Carrier>"], ["+compare(ShippingRequest, QuoteSelectionStrategy) : List<Quote>", "+quoteFor(carrier, service, request) : Quote"]),
    # ---------------- State
    "ShipmentState": ("abstract", [], ["+generateLabel(Shipment)", "+schedulePickup(Shipment, id)", "+unschedulePickup(Shipment)",
                                       "+cancel(Shipment, reason)", "+onTrackingEvent(Shipment, e)", "+markReturned(Shipment)", "+canStartReturn()"]),
    "CreatedState": ("", [], []), "LabelCreatedState": ("", [], []), "PickupScheduledState": ("", [], []), "InTransitState": ("", [], []),
    "OutForDeliveryState": ("", [], []), "DeliveryExceptionState": ("", [], []), "DeliveredState": ("", [], []),
    "CancelledState": ("", [], []), "ReturnedState": ("", [], []),
    # ---------------- Observer
    "ShipmentObserver": ("interface", [], ["+update(ShipmentUpdate)"]),
    "CustomerNotifier": ("", [], []), "MerchantNotifier": ("", [], []), "ExceptionMonitor": ("", [], []),
    "ReturnCompletionObserver": ("", ["-request : ReturnRequest"], []),
    # ---------------- Command
    "PickupCommand": ("interface", [], ["+execute()", "+undo()", "+describe() : String"]),
    "RequestPickupCommand": ("", [], []), "ConfirmPickupCommand": ("", [], []),
    "ReschedulePickupCommand": ("", ["-oldDate, oldSlot"], []), "CancelPickupCommand": ("", ["-previousStatus"], []),
    "DispatchCommandManager": ("Invoker", ["-history : Deque<PickupCommand>"], ["+execute(PickupCommand, actor)", "+undoLast(actor)"]),
    "PickupService": ("Receiver", [], ["+create(...)", "+confirm(p)", "+reschedule(p, date, slot)", "+cancel(p)", "+validate(...)"]),
    # ---------------- Chain of Responsibility
    "ReturnEligibilityHandler": ("abstract", ["-next : ReturnEligibilityHandler"], ["+linkWith(next)", "+handle(ReturnRequest) {final}", "#check(ReturnRequest) : String"]),
    "DeliveredStatusHandler": ("", [], []), "DuplicateReturnHandler": ("", [], []), "ReturnWindowHandler": ("", [], []),
    "ReturnableCategoryHandler": ("", [], []), "ItemConditionHandler": ("", [], []), "ReturnAuthorizationHandler": ("", [], []),
    "ReturnService": ("", [], ["+start(shipment, reason, condition, ...) : ReturnRequest"]),
    "ClaimHandler": ("abstract", ["-next : ClaimHandler"], ["+setNext(next)", "+handle(Claim) {final}", "#process(Claim) : boolean"]),
    "ClaimEligibilityHandler": ("", [], []), "LiabilityCapHandler": ("", [], []), "AutoApprovalHandler": ("", [], ["<= 500 EGP"]),
    "SupervisorApprovalHandler": ("", [], ["<= 3000 EGP"]), "AdminApprovalHandler": ("", [], []),
    "ClaimService": ("", [], ["+file(...) : Claim", "+decide(claim, reviewer, approve, note)"]),
    # ---------------- Template Method
    "ShipmentReport": ("abstract", [], ["+generate(List<Shipment>) : ReportResult {final}", "#include(Shipment) : boolean", "#group(...)",
                                        "#getColumns() {abstract}", "#buildRow(...) {abstract}", "#summarize(...) {abstract}"]),
    "CostReport": ("", [], []), "DeliveryPerformanceReport": ("", [], ["#include(Shipment)"]), "ReturnsClaimsReport": ("", [], ["#include(Shipment)"]),
    # ---------------- Facade + Proxy
    "ShippingPlatform": ("interface", [], ["+createShipment(ShipmentBuilder)", "+compareRates(...)", "+requestPickup(...)",
                                           "+syncTracking(...)", "+startReturn(...)", "+fileClaim(...)", "+generateReport(...)"]),
    "ShippingPlatformFacade": ("Facade / RealSubject", ["-pickupService, trackingService,", " returnService, claimService"], ["+createShipment(...)", "+startReturn(...)  // ..."]),
    "SecuredShippingPlatformProxy": ("Protection Proxy", ["-real : ShippingPlatform", "-user : User"], ["-require(Permission, action)", "+canSee(Shipment) : boolean", "+createShipment(...)  // check, then delegate"]),
    "MainFrame": ("GUI client", [], []),
}

GEN, IMPL, ASSOC, DEP, AGG, COMP = "gen", "impl", "assoc", "dep", "agg", "comp"
E = [
    ("Merchant", "User", GEN), ("Customer", "User", GEN), ("DispatchStaff", "User", GEN), ("Administrator", "User", GEN),
    ("EmailChannel", "NotificationChannel", IMPL), ("SmsChannel", "NotificationChannel", IMPL), ("DashboardChannel", "NotificationChannel", IMPL),
    ("User", "NotificationChannel", DEP, "creates"),
    ("FastExFactory", "CarrierFactory", IMPL), ("SwiftPostFactory", "CarrierFactory", IMPL), ("EcoShipFactory", "CarrierFactory", IMPL),
    ("Carrier", "CarrierFactory", DEP, "uses"), ("Carrier", "ServiceCatalog", ASSOC), ("Carrier", "RateCalculator", ASSOC),
    ("Carrier", "CarrierTrackingFeed", ASSOC),
    ("FastExCatalog", "ServiceCatalog", IMPL), ("SwiftPostCatalog", "ServiceCatalog", IMPL), ("EcoShipCatalog", "ServiceCatalog", IMPL),
    ("FastExRateCalculator", "RateCalculator", IMPL), ("SwiftPostRateCalculator", "RateCalculator", IMPL), ("EcoShipRateCalculator", "RateCalculator", IMPL),
    ("FastExFactory", "FastExCatalog", DEP, "creates"), ("FastExFactory", "FastExRateCalculator", DEP, "creates"),
    ("FastExFactory", "FastExTrackingAdapter", DEP, "creates"), ("FastExFactory", "ZplLabelRenderer", DEP, "creates"),
    ("SwiftPostFactory", "SwiftPostCatalog", DEP, "creates"), ("SwiftPostFactory", "SwiftPostRateCalculator", DEP, "creates"),
    ("SwiftPostFactory", "SwiftPostTrackingAdapter", DEP, "creates"), ("SwiftPostFactory", "HtmlLabelRenderer", DEP, "creates"),
    ("EcoShipFactory", "EcoShipCatalog", DEP, "creates"), ("EcoShipFactory", "EcoShipRateCalculator", DEP, "creates"),
    ("EcoShipFactory", "EcoShipTrackingAdapter", DEP, "creates"), ("EcoShipFactory", "PlainTextLabelRenderer", DEP, "creates"),
    ("FastExTrackingAdapter", "CarrierTrackingFeed", IMPL), ("SwiftPostTrackingAdapter", "CarrierTrackingFeed", IMPL),
    ("EcoShipTrackingAdapter", "CarrierTrackingFeed", IMPL),
    ("FastExTrackingAdapter", "FastExLegacyApi", ASSOC, "adaptee"), ("SwiftPostTrackingAdapter", "SwiftPostXmlService", ASSOC, "adaptee"),
    ("EcoShipTrackingAdapter", "EcoShipRestClient", ASSOC, "adaptee"),
    ("TrackingSyncService", "CarrierTrackingFeed", DEP, "client"), ("TrackingSyncService", "Shipment", DEP, "applyTrackingEvent"),
    ("ShippingLabel", "Label", GEN), ("ReturnLabel", "Label", GEN), ("Label", "LabelRenderer", AGG, "bridge"),
    ("PlainTextLabelRenderer", "LabelRenderer", IMPL), ("HtmlLabelRenderer", "LabelRenderer", IMPL), ("ZplLabelRenderer", "LabelRenderer", IMPL),
    ("ShippingLabel", "Shipment", ASSOC),
    ("ShipmentItem", "Prototype", GEN), ("Shipment", "Prototype", IMPL),
    ("Parcel", "ShipmentItem", IMPL), ("ParcelBundle", "ShipmentItem", IMPL), ("ParcelBundle", "ShipmentItem", AGG, "children 0..*"),
    ("ShipmentTemplateRegistry", "Shipment", AGG, "prototypes"),
    ("ShipmentBuilder", "Shipment", DEP, "builds"), ("ShipmentBuilder", "ShipmentItem", ASSOC, "items"), ("ShipmentBuilder", "ParcelBundle", DEP, "consolidates"),
    ("Shipment", "ShipmentItem", COMP, "contents"), ("Shipment", "Quote", ASSOC, "reserved service"),
    ("Shipment", "ShipmentState", ASSOC, "state"), ("Shipment", "ShipmentObserver", AGG, "observers 0..*"),
    ("BaseQuote", "Quote", IMPL), ("QuoteDecorator", "Quote", IMPL), ("QuoteDecorator", "Quote", AGG, "wrapped"),
    ("InsuranceDecorator", "QuoteDecorator", GEN), ("SignatureDecorator", "QuoteDecorator", GEN),
    ("FragileHandlingDecorator", "QuoteDecorator", GEN), ("SaturdayDeliveryDecorator", "QuoteDecorator", GEN),
    ("BaseQuote", "Carrier", ASSOC),
    ("CheapestFirstStrategy", "QuoteSelectionStrategy", IMPL), ("FastestFirstStrategy", "QuoteSelectionStrategy", IMPL),
    ("BestValueStrategy", "QuoteSelectionStrategy", IMPL), ("RateComparisonService", "QuoteSelectionStrategy", DEP, "ranks with"),
    ("RateComparisonService", "Carrier", ASSOC, "carriers"), ("RateComparisonService", "QuoteDecorator", DEP, "wraps options"),
    ("RateComparisonService", "BaseQuote", DEP, "creates"),
]
for st in ["CreatedState", "LabelCreatedState", "PickupScheduledState", "InTransitState", "OutForDeliveryState",
           "DeliveryExceptionState", "DeliveredState", "CancelledState", "ReturnedState"]:
    E.append((st, "ShipmentState", GEN))
for ob in ["CustomerNotifier", "MerchantNotifier", "ExceptionMonitor", "ReturnCompletionObserver"]:
    E.append((ob, "ShipmentObserver", IMPL))
E += [("CustomerNotifier", "User", DEP, "notify()"), ("MerchantNotifier", "User", DEP, "notify()"),
      ("ExceptionMonitor", "DataStore", DEP, "alerts")]
for c in ["RequestPickupCommand", "ConfirmPickupCommand", "ReschedulePickupCommand", "CancelPickupCommand"]:
    E.append((c, "PickupCommand", IMPL))
    E.append((c, "PickupService", ASSOC, "receiver"))
E += [("DispatchCommandManager", "PickupCommand", AGG, "history"), ("PickupService", "Shipment", DEP, "schedulePickup()")]
prev = None
for h in ["DeliveredStatusHandler", "DuplicateReturnHandler", "ReturnWindowHandler", "ReturnableCategoryHandler",
          "ItemConditionHandler", "ReturnAuthorizationHandler"]:
    E.append((h, "ReturnEligibilityHandler", GEN))
E += [("ReturnEligibilityHandler", "ReturnEligibilityHandler", ASSOC, "next"), ("ReturnService", "ReturnEligibilityHandler", ASSOC, "chain"),
      ("ReturnService", "Shipment", DEP, "copyAsReturn()"), ("ReturnService", "ReturnCompletionObserver", DEP, "attaches")]
for h in ["ClaimEligibilityHandler", "LiabilityCapHandler", "AutoApprovalHandler", "SupervisorApprovalHandler", "AdminApprovalHandler"]:
    E.append((h, "ClaimHandler", GEN))
E += [("ClaimHandler", "ClaimHandler", ASSOC, "next"), ("ClaimService", "ClaimHandler", ASSOC, "chain")]
for r in ["CostReport", "DeliveryPerformanceReport", "ReturnsClaimsReport"]:
    E.append((r, "ShipmentReport", GEN))
E += [("ShippingPlatformFacade", "ShippingPlatform", IMPL), ("SecuredShippingPlatformProxy", "ShippingPlatform", IMPL),
      ("SecuredShippingPlatformProxy", "ShippingPlatformFacade", ASSOC, "real subject"), ("SecuredShippingPlatformProxy", "User", ASSOC, "current user"),
      ("MainFrame", "ShippingPlatform", ASSOC, "api"),
      ("ShippingPlatformFacade", "RateComparisonService", DEP), ("ShippingPlatformFacade", "DispatchCommandManager", DEP),
      ("ShippingPlatformFacade", "TrackingSyncService", DEP), ("ShippingPlatformFacade", "ReturnService", DEP),
      ("ShippingPlatformFacade", "ClaimService", DEP), ("ShippingPlatformFacade", "ShipmentReport", DEP),
      ("ShippingPlatformFacade", "Label", DEP), ("ShippingPlatformFacade", "DataStore", DEP, "getInstance()")]

PATTERNS = [
    ("Singleton", "Creational", ["DataStore", "ShippingPlatformFacade", "ExceptionMonitor"]),
    ("Factory Method", "Creational", ["User", "Merchant", "Customer", "DispatchStaff", "Administrator", "NotificationChannel",
                                      "EmailChannel", "SmsChannel", "DashboardChannel", "CustomerNotifier", "MerchantNotifier"]),
    ("Abstract Factory", "Creational", ["CarrierFactory", "FastExFactory", "SwiftPostFactory", "EcoShipFactory", "Carrier", "ServiceCatalog",
                                        "RateCalculator", "CarrierTrackingFeed", "LabelRenderer", "FastExCatalog", "SwiftPostCatalog",
                                        "EcoShipCatalog", "FastExRateCalculator", "SwiftPostRateCalculator", "EcoShipRateCalculator",
                                        "FastExTrackingAdapter", "SwiftPostTrackingAdapter", "EcoShipTrackingAdapter",
                                        "ZplLabelRenderer", "HtmlLabelRenderer", "PlainTextLabelRenderer"]),
    ("Builder", "Creational", ["ShipmentBuilder", "Shipment", "ShipmentItem", "ParcelBundle", "Quote"]),
    ("Prototype", "Creational", ["Prototype", "Shipment", "ShipmentItem", "Parcel", "ParcelBundle", "ShipmentTemplateRegistry", "ReturnService"]),
    ("Adapter", "Structural", ["CarrierTrackingFeed", "FastExTrackingAdapter", "SwiftPostTrackingAdapter", "EcoShipTrackingAdapter",
                               "FastExLegacyApi", "SwiftPostXmlService", "EcoShipRestClient", "TrackingSyncService", "Shipment"]),
    ("Bridge", "Structural", ["Label", "ShippingLabel", "ReturnLabel", "LabelRenderer", "PlainTextLabelRenderer", "HtmlLabelRenderer",
                              "ZplLabelRenderer", "Shipment", "ShippingPlatformFacade"]),
    ("Composite", "Structural", ["ShipmentItem", "Parcel", "ParcelBundle", "Shipment", "ShipmentBuilder"]),
    ("Decorator", "Structural", ["Quote", "BaseQuote", "QuoteDecorator", "InsuranceDecorator", "SignatureDecorator", "FragileHandlingDecorator",
                                 "SaturdayDeliveryDecorator", "RateComparisonService"]),
    ("Facade", "Structural", ["MainFrame", "ShippingPlatform", "ShippingPlatformFacade", "RateComparisonService", "DispatchCommandManager",
                              "TrackingSyncService", "ReturnService", "ClaimService", "ShipmentReport", "Label", "DataStore"]),
    ("Proxy", "Structural", ["MainFrame", "ShippingPlatform", "ShippingPlatformFacade", "SecuredShippingPlatformProxy", "User"]),
    ("Strategy", "Behavioral", ["QuoteSelectionStrategy", "CheapestFirstStrategy", "FastestFirstStrategy", "BestValueStrategy",
                                "RateComparisonService", "Quote"]),
    ("State", "Behavioral", ["Shipment", "ShipmentState", "CreatedState", "LabelCreatedState", "PickupScheduledState", "InTransitState",
                             "OutForDeliveryState", "DeliveryExceptionState", "DeliveredState", "CancelledState", "ReturnedState"]),
    ("Observer", "Behavioral", ["Shipment", "ShipmentObserver", "CustomerNotifier", "MerchantNotifier", "ExceptionMonitor",
                                "ReturnCompletionObserver", "User", "DataStore", "ReturnService"]),
    ("Command", "Behavioral", ["PickupCommand", "RequestPickupCommand", "ConfirmPickupCommand", "ReschedulePickupCommand",
                               "CancelPickupCommand", "DispatchCommandManager", "PickupService", "Shipment", "ShippingPlatformFacade"]),
    ("Chain of Responsibility", "Behavioral", ["ReturnEligibilityHandler", "DeliveredStatusHandler", "DuplicateReturnHandler",
                                               "ReturnWindowHandler", "ReturnableCategoryHandler", "ItemConditionHandler",
                                               "ReturnAuthorizationHandler", "ReturnService", "ClaimHandler", "ClaimEligibilityHandler",
                                               "LiabilityCapHandler", "AutoApprovalHandler", "SupervisorApprovalHandler",
                                               "AdminApprovalHandler", "ClaimService"]),
    ("Template Method", "Behavioral", ["ShipmentReport", "CostReport", "DeliveryPerformanceReport", "ReturnsClaimsReport", "ShippingPlatformFacade"]),
]

CAT_COLOR = {"Creational": "#FEF3C7", "Structural": "#DBEAFE", "Behavioral": "#DCFCE7"}
CAT_BORDER = {"Creational": "#D97706", "Structural": "#2563EB", "Behavioral": "#16A34A"}


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("{", "&#123;").replace("}", "&#125;")


def node(name, fill="#FFFFFF", detail=True):
    stereo, attrs, ops = C[name]
    title = ""
    if stereo:
        title += '<FONT POINT-SIZE="9">&laquo;' + esc(stereo) + '&raquo;</FONT><BR/>'
    italic = stereo in ("abstract", "interface")
    title += ("<I><B>%s</B></I>" if italic else "<B>%s</B>") % name
    rows = ['<TR><TD BGCOLOR="%s">%s</TD></TR>' % (fill, title)]
    if detail and (attrs or ops):
        rows.append('<TR><TD ALIGN="LEFT" BALIGN="LEFT">%s</TD></TR>' % ("<BR/>".join(esc(a) for a in attrs) or " "))
        rows.append('<TR><TD ALIGN="LEFT" BALIGN="LEFT">%s</TD></TR>' % ("<BR/>".join(esc(o) for o in ops) or " "))
    return '  "%s" [label=<<TABLE BORDER="0" CELLBORDER="1" CELLSPACING="0" CELLPADDING="4">%s</TABLE>>];\n' % (name, "".join(rows))


def edge(e):
    a, b, kind = e[0], e[1], e[2]
    label = e[3] if len(e) > 3 else ""
    style = {
        GEN: 'arrowhead=empty, style=solid',
        IMPL: 'arrowhead=empty, style=dashed',
        ASSOC: 'arrowhead=vee, style=solid',
        DEP: 'arrowhead=vee, style=dashed, color="#6B7280"',
        AGG: 'arrowtail=odiamond, dir=both, arrowhead=vee, style=solid',
        COMP: 'arrowtail=diamond, dir=both, arrowhead=vee, style=solid',
    }[kind]
    lab = ', label="%s", fontsize=9, fontcolor="#374151"' % label if label else ""
    return '  "%s" -> "%s" [%s%s];\n' % (a, b, style, lab)


HEADER = ('digraph G {\n  graph [rankdir=BT, fontname="Helvetica", fontsize=12, nodesep=0.35, ranksep=0.55, splines=true, '
          'bgcolor="white", pad=0.3%s];\n  node [shape=plain, fontname="Helvetica", fontsize=10];\n  edge [fontname="Helvetica"];\n')


def write_and_render(path_base, dot):
    with open(path_base + ".dot", "w") as f:
        f.write(dot)
    for fmt in ("png", "svg", "pdf"):
        args = ["dot", "-T" + fmt, path_base + ".dot", "-o", path_base + "." + fmt]
        if fmt == "png":
            args.insert(1, "-Gdpi=110")
        subprocess.run(args, check=True)


def pattern_diagram(title, category, members):
    dot = HEADER % (', label=<<B>%s</B> (%s pattern) - concrete participants in ParcelHub>, labelloc=t' % (esc(title), category))
    member_set = set(members)
    for m in members:
        dot += node(m, CAT_COLOR[category] if m == members[0] or C[m][0] in ("interface", "abstract") else "#FFFFFF")
    for e in E:
        if e[0] in member_set and e[1] in member_set:
            dot += edge(e)
    return dot + "}\n"


def overview():
    owner = {}
    for title, cat, members in PATTERNS:
        for m in members:
            owner.setdefault(m, (title, cat))
    # central classes shown in a neutral "core" cluster
    core = ["Shipment", "ShipmentItem", "Quote", "User", "DataStore", "ShippingPlatformFacade", "Carrier"]
    for c in core:
        owner[c] = ("Core", "Core")
    dot = HEADER % (', label=<<B>ParcelHub - Multi-Carrier Parcel Shipping &amp; Returns Platform: UML class diagram</B><BR/>'
                    'yellow = creational, blue = structural, green = behavioural; arrows: hollow triangle = inheritance/realization, '
                    'diamond = aggregation/composition, dashed = dependency>, labelloc=t, newrank=true, compound=true')
    groups = {}
    for name, (title, cat) in owner.items():
        groups.setdefault((title, cat), []).append(name)
    i = 0
    for (title, cat), names in groups.items():
        i += 1
        if cat == "Core":
            dot += '  subgraph cluster_core {\n  label=<<B>Core domain &amp; entry point</B>>; style="rounded,filled"; fillcolor="#F3F4F6"; color="#6B7280";\n'
            for n in names:
                dot += "  " + node(n, "#E5E7EB")
            dot += "  }\n"
            continue
        dot += '  subgraph cluster_%d {\n  label=<<B>%s</B> <FONT POINT-SIZE="9">(%s)</FONT>>; style="rounded,filled"; fillcolor="%s"; color="%s";\n' % (
            i, esc(title), cat, CAT_COLOR[cat], CAT_BORDER[cat])
        for n in names:
            dot += "  " + node(n, "#FFFFFF", detail=C[n][0] in ("interface", "abstract", "Singleton", "Invoker", "Receiver",
                                                                   "Facade / RealSubject", "Protection Proxy") or n in ("ShipmentBuilder", "ParcelBundle", "Label"))
        dot += "  }\n"
    for e in E:
        dot += edge(e)
    return dot + "}\n"


MAIN = [  # (class, pattern role shown on the diagram, category)
    ("MainFrame", "GUI client", "Core"), ("ShippingPlatform", "Facade interface / Proxy subject", "Structural"),
    ("SecuredShippingPlatformProxy", "Proxy", "Structural"), ("ShippingPlatformFacade", "Facade", "Structural"),
    ("DataStore", "Singleton", "Creational"), ("User", "Factory Method creator", "Creational"),
    ("NotificationChannel", "Factory Method product", "Creational"),
    ("RateComparisonService", "Strategy context", "Behavioral"), ("QuoteSelectionStrategy", "Strategy", "Behavioral"),
    ("Quote", "Decorator component", "Structural"), ("BaseQuote", "Decorator concrete component", "Structural"),
    ("QuoteDecorator", "Decorator", "Structural"),
    ("Carrier", "Abstract Factory client", "Creational"), ("CarrierFactory", "Abstract Factory", "Creational"),
    ("ServiceCatalog", "Abstract product", "Creational"), ("RateCalculator", "Abstract product", "Creational"),
    ("CarrierTrackingFeed", "Adapter target / abstract product", "Structural"), ("FastExTrackingAdapter", "Adapter", "Structural"),
    ("FastExLegacyApi", "Adaptee", "Structural"), ("TrackingSyncService", "Adapter client", "Core"),
    ("ShipmentBuilder", "Builder", "Creational"), ("Shipment", "Product / Prototype / State context / Subject", "Core"),
    ("Prototype", "Prototype", "Creational"), ("ShipmentTemplateRegistry", "Prototype registry", "Creational"),
    ("ShipmentItem", "Composite component", "Structural"), ("Parcel", "Composite leaf", "Structural"),
    ("ParcelBundle", "Composite", "Structural"),
    ("ShipmentState", "State", "Behavioral"), ("ShipmentObserver", "Observer", "Behavioral"),
    ("Label", "Bridge abstraction", "Structural"), ("LabelRenderer", "Bridge implementor / abstract product", "Structural"),
    ("PickupService", "Command receiver", "Behavioral"), ("PickupCommand", "Command", "Behavioral"),
    ("DispatchCommandManager", "Command invoker", "Behavioral"),
    ("ReturnService", "Chain client", "Behavioral"), ("ReturnEligibilityHandler", "Chain handler", "Behavioral"),
    ("ClaimService", "Chain client", "Behavioral"), ("ClaimHandler", "Chain handler", "Behavioral"),
    ("ShipmentReport", "Template Method", "Behavioral"),
]

EXTRA_MAIN_EDGES = [
    ("CarrierFactory", "LabelRenderer", DEP, "creates"), ("CarrierFactory", "CarrierTrackingFeed", DEP, "creates"),
    ("CarrierFactory", "ServiceCatalog", DEP, "creates"), ("CarrierFactory", "RateCalculator", DEP, "creates"),
    ("Label", "Shipment", DEP, "renders"), ("PickupCommand", "PickupService", ASSOC, "receiver"),
    ("ShipmentObserver", "User", DEP, "notify()"), ("ShippingPlatformFacade", "ShipmentBuilder", DEP, "build()"),
    ("ReturnService", "Prototype", DEP, "copyAsReturn()"), ("ClaimHandler", "Shipment", DEP, "checks"),
    ("ReturnEligibilityHandler", "Shipment", DEP, "checks"), ("ShipmentState", "Shipment", DEP, "transitionTo()"),
    ("RateComparisonService", "Quote", DEP, "creates & decorates"), ("ShipmentReport", "Shipment", DEP, "reads"),
]


def main_diagram():
    names = [m[0] for m in MAIN]
    role = {m[0]: m for m in MAIN}
    dot = HEADER % (', label=<<B>ParcelHub - main class diagram (major components and how the 17 GoF patterns connect)</B><BR/>'
                    '<FONT POINT-SIZE="10">fill: yellow = creational, blue = structural, green = behavioural, grey = core; '
                    'hollow triangle = inheritance / realization, diamond = aggregation / composition, dashed = dependency. '
                    'Per-pattern diagrams with every concrete participant are in uml/patterns/.</FONT>>, labelloc=t')
    fills = dict(CAT_COLOR)
    fills["Core"] = "#E5E7EB"
    for n in names:
        stereo, attrs, ops = C[n]
        r = role[n]
        title = '<FONT POINT-SIZE="9">&laquo;' + esc(r[1]) + '&raquo;</FONT><BR/>'
        title += ("<I><B>%s</B></I>" if stereo in ("abstract", "interface") else "<B>%s</B>") % n
        rows = ['<TR><TD BGCOLOR="%s">%s</TD></TR>' % (fills[r[2]], title)]
        if ops:
            rows.append('<TR><TD ALIGN="LEFT" BALIGN="LEFT">%s</TD></TR>' % "<BR/>".join(esc(o) for o in ops[:4]))
        dot += '  "%s" [label=<<TABLE BORDER="0" CELLBORDER="1" CELLSPACING="0" CELLPADDING="4">%s</TABLE>>];\n' % (n, "".join(rows))
    sel = set(names)
    for e in E + EXTRA_MAIN_EDGES:
        if e[0] in sel and e[1] in sel and e[0] != e[1]:
            dot += edge(e)
    return dot + "}\n"


def main():
    os.makedirs(os.path.join(HERE, "patterns"), exist_ok=True)
    write_and_render(os.path.join(HERE, "ParcelHub_UML_main"), main_diagram())
    for idx, (title, cat, members) in enumerate(PATTERNS, 1):
        fname = "%02d_%s" % (idx, title.replace(" ", "_"))
        write_and_render(os.path.join(HERE, "patterns", fname), pattern_diagram(title, cat, members))
    print("UML diagrams written to", HERE)


if __name__ == "__main__":
    main()
