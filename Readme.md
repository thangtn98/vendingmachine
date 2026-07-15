# Design a Vending Machine

Trong chương này, chúng ta thiết kế hướng đối tượng cho một **máy bán hàng tự động (vending machine)**. Người dùng bỏ tiền vào máy, chọn một sản phẩm theo mã, máy kiểm tra đủ tiền và còn hàng rồi **nhả sản phẩm và trả tiền thừa**. Người dùng cũng có thể hủy để lấy lại tiền. Phía sau, máy phải luôn ở **một trạng thái xác định** — chưa có tiền, đã có tiền, đang nhả hàng — và mỗi trạng thái phản ứng khác nhau với cùng một thao tác.

Đây là bài toán "quốc dân" của **State Pattern**: hành vi của máy thay đổi theo trạng thái nội bộ, và ta muốn tránh một khối `if/switch` khổng lồ. Như mọi bài OOD, ta bắt đầu từ requirements.

---

## 1. Requirements Gathering

Một prompt điển hình interviewer có thể đưa ra:

> "Bạn đứng trước một máy bán nước. Bạn bỏ vài đồng xu vào, chọn một loại nước theo mã (vd A1), máy kiểm tra bạn bỏ đủ tiền chưa và còn hàng không, rồi nhả chai nước và trả lại tiền thừa. Nếu đổi ý, bạn bấm hủy để lấy lại tiền. Hãy thiết kế hệ thống điều khiển chiếc máy này."

### Requirements clarification

**Candidate:** Người dùng thao tác với máy như thế nào?
**Interviewer:** Bỏ tiền (nhiều mệnh giá xu), chọn sản phẩm theo mã, máy nhả hàng và trả tiền thừa.

**Candidate:** Máy hỗ trợ những mệnh giá nào?
**Interviewer:** Nhiều mệnh giá xu khác nhau.

**Candidate:** Nếu bỏ chưa đủ tiền, hoặc sản phẩm hết hàng thì sao?
**Interviewer:** Chưa đủ tiền thì máy chờ bỏ thêm hoặc cho hủy; hết hàng thì báo và cho chọn lại.

**Candidate:** Có cho hủy giữa chừng để lấy lại tiền không?
**Interviewer:** Có, hủy thì hoàn toàn bộ số tiền đã bỏ.

**Candidate:** Máy có trả tiền thừa không? Xử lý trường hợp không đủ tiền lẻ thế nào?
**Interviewer:** Có trả tiền thừa. Xử lý được tình huống thiếu tiền lẻ là điểm cộng.

**Candidate:** Admin có nạp hàng và thu tiền không?
**Interviewer:** Có.

### Functional requirements

- Người dùng bỏ tiền nhiều mệnh giá, chọn sản phẩm theo mã, nhận hàng và tiền thừa.
- Người dùng có thể **hủy** giao dịch và được **hoàn tiền**.
- Máy báo lỗi hợp lý: **chưa đủ tiền**, **hết hàng**.
- Máy trả **tiền thừa** sau khi nhả hàng.
- Admin nạp hàng (restock), thu tiền, nạp thêm tiền lẻ.

### Non-functional requirements

- **Correctness (state machine):** máy luôn ở một trạng thái xác định; chuyển trạng thái rõ ràng, không nhả hàng khi chưa đủ tiền.
- **Reliability:** không làm mất tiền của khách; tiền và hàng tồn luôn nhất quán.
- **Extensibility:** dễ thêm trạng thái mới (vd bảo trì) hoặc phương thức thanh toán mới (thẻ) mà không sửa code cũ.

Với các yêu cầu này, ta xác định các đối tượng cốt lõi.

---

## 2. Identify Core Objects

- **VendingMachine:** đối tượng trung tâm đóng vai trò **context** của State Pattern. Nó giữ trạng thái hiện tại, số tiền đã bỏ, sản phẩm được chọn, và **ủy thác** mọi thao tác cho trạng thái hiện tại.
- **State:** interface định nghĩa các thao tác (`insertCoin`, `selectProduct`, `dispense`, `refund`). Mỗi trạng thái cụ thể hiện thực khác nhau.
- **IdleState:** trạng thái chưa có tiền — chấp nhận bỏ tiền, từ chối chọn sản phẩm.
- **HasMoneyState:** trạng thái đã có tiền — cho bỏ thêm, cho chọn sản phẩm (nếu đủ tiền và còn hàng), cho hủy.
- **DispenseState:** trạng thái đang nhả hàng — nhả sản phẩm, trả tiền thừa, rồi quay về `IdleState`.
- **Product:** một mặt hàng, gồm mã, tên và giá.
- **Inventory:** quản lý danh mục sản phẩm và số lượng tồn theo từng mã.
- **Coin:** enum các mệnh giá tiền.

> **Design choice:** Dùng **State Pattern** thay vì một biến `status` cộng chuỗi `if/switch` trong mỗi phương thức. Với `if/switch`, mỗi lần thêm thao tác hay trạng thái bạn phải sửa nhiều chỗ và dễ sót. Với State Pattern, hành vi của từng trạng thái nằm gọn trong class của nó; thêm trạng thái mới (vd `MaintenanceState`) chỉ là viết một class mới.

> **Design choice:** Tách `Inventory` khỏi `VendingMachine`. Máy chỉ điều phối luồng (nhận tiền → chọn → nhả); việc kiểm tra tồn kho, trừ hàng, nạp hàng thuộc về `Inventory`. Tách concern giúp mỗi class một trách nhiệm.

---

## 3. Design Class Diagram

### 3.1. Sơ đồ chuyển trạng thái (state transitions)

Trước khi vào class, hình dung máy chuyển trạng thái thế nào:

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> HasMoney : insertCoin
    HasMoney --> HasMoney : insertCoin (bỏ thêm)
    HasMoney --> Dispense : selectProduct (đủ tiền + còn hàng)
    HasMoney --> Idle : refund (hoàn tiền)
    Dispense --> Idle : nhả hàng + trả tiền thừa
```

> **Design choice:** Ba trạng thái là đủ cho phạm vi cơ bản. `selectProduct` khi chưa đủ tiền **không** đổi trạng thái (vẫn ở `HasMoney`), chỉ báo lỗi — đây là chi tiết nhiều người mô hình sai.

### 3.2. State và VendingMachine (State Pattern)

`State` là interface; `VendingMachine` là context giữ trạng thái hiện tại và ủy thác mọi thao tác cho nó.

```mermaid
classDiagram
    class State {
        <<interface>>
        +insertCoin(Coin) void
        +selectProduct(String) void
        +dispense() void
        +refund() void
    }
    class IdleState
    class HasMoneyState
    class DispenseState
    class VendingMachine {
        -State currentState
        -Inventory inventory
        -int balance
        -String selectedProductCode
        +insertCoin(Coin) void
        +selectProduct(String) void
        +dispense() void
        +refund() void
        +setState(State) void
    }
    State <|.. IdleState
    State <|.. HasMoneyState
    State <|.. DispenseState
    VendingMachine --> State : currentState
    IdleState --> VendingMachine
    HasMoneyState --> VendingMachine
    DispenseState --> VendingMachine
```

> **Design choice:** Mỗi state giữ một tham chiếu ngược tới `VendingMachine` để đọc/đổi số dư, đổi trạng thái và gọi `Inventory`. Context và state trỏ lẫn nhau — đây là cấu trúc chuẩn của State Pattern.

### 3.3. Product, Inventory, Coin

```mermaid
classDiagram
    class Product {
        -String code
        -String name
        -int price
        +getPrice() int
        +getName() String
    }
    class Inventory {
        -Map~String, Product~ products
        -Map~String, Integer~ stock
        +isAvailable(String) boolean
        +getProduct(String) Product
        +reduceStock(String) void
        +addStock(String, Product, int) void
    }
    class Coin {
        <<enumeration>>
        PENNY
        NICKEL
        DIME
        QUARTER
    }
    Inventory "1" o-- "*" Product
```

> **Design choice:** `Inventory` dùng hai `Map` khóa theo mã sản phẩm: một map `code -> Product` (thông tin), một map `code -> quantity` (tồn kho). Tra cứu và trừ hàng đều O(1).

---

## 4. Code

### 4.1. Coin và Product

```java
public enum Coin {
    PENNY(1),
    NICKEL(5),
    DIME(10),
    QUARTER(25);

    private final int value;   // giá trị tính bằng cent
    Coin(int value) { this.value = value; }
    public int getValue() { return value; }
}

public class Product {
    private final String code;   // vd "A1"
    private final String name;
    private final int price;     // cent

    public Product(String code, String name, int price) {
        this.code = code;
        this.name = name;
        this.price = price;
    }

    public String getCode()  { return code; }
    public String getName()  { return name; }
    public int getPrice()    { return price; }
}
```

### 4.2. Inventory

```java
public class Inventory {
    private final Map<String, Product> products = new HashMap<>();
    private final Map<String, Integer> stock = new HashMap<>();

    public void addStock(String code, Product product, int quantity) {
        products.put(code, product);
        stock.merge(code, quantity, Integer::sum);
    }

    public boolean isAvailable(String code) {
        return stock.getOrDefault(code, 0) > 0;
    }

    public Product getProduct(String code) {
        return products.get(code);
    }

    public void reduceStock(String code) {
        stock.computeIfPresent(code, (k, qty) -> qty - 1);
    }
}
```

> **Implementation choice:** `addStock` dùng `merge` để cộng dồn khi nạp thêm hàng cùng mã. `isAvailable` kiểm tra tồn > 0 trước khi cho chọn — chặn việc nhả hàng khi đã hết.

### 4.3. State interface

```java
public interface State {
    void insertCoin(Coin coin);
    void selectProduct(String code);
    void dispense();
    void refund();
}
```

> **Implementation choice:** Cả bốn thao tác nằm trong interface, kể cả những thao tác "không hợp lệ" ở một số trạng thái. Ở trạng thái không hỗ trợ, state chỉ báo lỗi thay vì thực thi — nhờ vậy `VendingMachine` không cần biết thao tác nào hợp lệ ở đâu.

### 4.4. VendingMachine (context)

```java
public class VendingMachine {
    private final State idleState;
    private final State hasMoneyState;
    private final State dispenseState;
    private State currentState;

    private final Inventory inventory;
    private int balance;                 // tổng tiền đã bỏ vào (cent)
    private String selectedProductCode;

    public VendingMachine(Inventory inventory) {
        this.inventory = inventory;
        this.idleState = new IdleState(this);
        this.hasMoneyState = new HasMoneyState(this);
        this.dispenseState = new DispenseState(this);
        this.currentState = idleState;   // khởi đầu ở Idle
        this.balance = 0;
    }

    // Ủy thác mọi thao tác cho trạng thái hiện tại
    public void insertCoin(Coin coin)      { currentState.insertCoin(coin); }
    public void selectProduct(String code) { currentState.selectProduct(code); }
    public void dispense()                 { currentState.dispense(); }
    public void refund()                   { currentState.refund(); }

    // Hỗ trợ cho các state
    public void addBalance(int amount) { this.balance += amount; }
    public void resetBalance()         { this.balance = 0; }
    public int  getBalance()           { return balance; }

    public void returnChange(int amount) {
        System.out.println("Trả tiền thừa: " + amount + " cent");
    }
    public void refundBalance() {
        System.out.println("Hoàn tiền: " + balance + " cent");
        resetBalance();
    }

    public Inventory getInventory() { return inventory; }
    public String getSelectedProductCode() { return selectedProductCode; }
    public void setSelectedProductCode(String code) { this.selectedProductCode = code; }

    public void setState(State state) { this.currentState = state; }
    public State getIdleState()     { return idleState; }
    public State getHasMoneyState() { return hasMoneyState; }
    public State getDispenseState() { return dispenseState; }
}
```

> **Implementation choice:** Tạo sẵn ba đối tượng state một lần trong constructor và tái dùng, thay vì `new` mỗi lần chuyển trạng thái. Các state không giữ dữ liệu phiên (dữ liệu nằm ở `VendingMachine`) nên chia sẻ được.

### 4.5. IdleState

```java
public class IdleState implements State {
    private final VendingMachine machine;
    public IdleState(VendingMachine machine) { this.machine = machine; }

    @Override
    public void insertCoin(Coin coin) {
        machine.addBalance(coin.getValue());
        machine.setState(machine.getHasMoneyState());   // có tiền -> chuyển trạng thái
    }

    @Override
    public void selectProduct(String code) {
        System.out.println("Vui lòng bỏ tiền trước.");
    }

    @Override
    public void dispense() {
        System.out.println("Chưa chọn sản phẩm.");
    }

    @Override
    public void refund() {
        System.out.println("Chưa có tiền để hoàn.");
    }
}
```

### 4.6. HasMoneyState

```java
public class HasMoneyState implements State {
    private final VendingMachine machine;
    public HasMoneyState(VendingMachine machine) { this.machine = machine; }

    @Override
    public void insertCoin(Coin coin) {
        machine.addBalance(coin.getValue());            // cho bỏ thêm
    }

    @Override
    public void selectProduct(String code) {
        Inventory inventory = machine.getInventory();
        if (!inventory.isAvailable(code)) {
            System.out.println("Hết hàng, chọn sản phẩm khác.");
            return;                                      // vẫn ở HasMoney
        }
        Product product = inventory.getProduct(code);
        if (machine.getBalance() < product.getPrice()) {
            System.out.println("Chưa đủ tiền, bỏ thêm hoặc bấm hủy.");
            return;                                      // vẫn ở HasMoney
        }
        machine.setSelectedProductCode(code);
        machine.setState(machine.getDispenseState());    // đủ điều kiện -> nhả hàng
        machine.dispense();
    }

    @Override
    public void dispense() {
        System.out.println("Hãy chọn sản phẩm trước.");
    }

    @Override
    public void refund() {
        machine.refundBalance();
        machine.setState(machine.getIdleState());
    }
}
```

> **Implementation choice:** Khi `selectProduct` chưa đủ điều kiện (hết hàng / thiếu tiền), state **không đổi trạng thái**, chỉ báo lỗi — người dùng có thể bỏ thêm tiền hoặc chọn lại. Chỉ khi đủ tiền và còn hàng mới chuyển sang `DispenseState`.

### 4.7. DispenseState

```java
public class DispenseState implements State {
    private final VendingMachine machine;
    public DispenseState(VendingMachine machine) { this.machine = machine; }

    @Override
    public void insertCoin(Coin coin) {
        System.out.println("Đang nhả hàng, vui lòng đợi.");
    }

    @Override
    public void selectProduct(String code) {
        System.out.println("Đang nhả hàng, vui lòng đợi.");
    }

    @Override
    public void dispense() {
        String code = machine.getSelectedProductCode();
        Product product = machine.getInventory().getProduct(code);

        machine.getInventory().reduceStock(code);        // trừ tồn kho
        int change = machine.getBalance() - product.getPrice();
        if (change > 0) {
            machine.returnChange(change);                // trả tiền thừa
        }

        System.out.println("Đã nhả: " + product.getName());
        machine.resetBalance();
        machine.setSelectedProductCode(null);
        machine.setState(machine.getIdleState());        // quay về Idle
    }

    @Override
    public void refund() {
        System.out.println("Không thể hủy khi đang nhả hàng.");
    }
}
```

> **Implementation choice:** Trình tự trong `dispense()` phải đúng: trừ kho → tính và trả tiền thừa → reset số dư → quay về `Idle`. Reset số dư trước khi chuyển trạng thái để lần giao dịch sau bắt đầu sạch sẽ.

### 4.8. Ví dụ sử dụng

```java
Inventory inventory = new Inventory();
inventory.addStock("A1", new Product("A1", "Coca", 75), 5);

VendingMachine machine = new VendingMachine(inventory);

machine.insertCoin(Coin.QUARTER);   // 25  -> HasMoney
machine.insertCoin(Coin.QUARTER);   // 50
machine.insertCoin(Coin.QUARTER);   // 75
machine.selectProduct("A1");        // đủ tiền -> nhả "Coca", tiền thừa 0, về Idle
```

---

## 5. Deep Dive Topics

### 5.1. Trả tiền thừa và trường hợp thiếu tiền lẻ

Trả tiền thừa là một bài toán đổi tiền: cho số tiền thừa và tập mệnh giá đang có trong máy, tìm cách trả bằng ít đồng nhất (greedy với các hệ tiền tệ thông thường, hoặc quy hoạch động cho hệ mệnh giá bất kỳ). Điểm quan trọng interviewer hay hỏi: **nếu máy không đủ tiền lẻ để trả thừa thì sao?** Cách xử lý tốt là kiểm tra khả năng trả thừa **trước khi** nhả hàng; nếu không trả được, từ chối giao dịch và hoàn lại tiền đã bỏ, thay vì nhả hàng rồi kẹt.

```java
public class ChangeDispenser {
    private final Map<Coin, Integer> coinStock;   // mệnh giá -> số lượng còn

    // Trả về true nếu trả thừa thành công (greedy từ mệnh giá lớn xuống)
    public boolean dispenseChange(int amount) {
        Map<Coin, Integer> toReturn = new HashMap<>();
        Coin[] coins = { Coin.QUARTER, Coin.DIME, Coin.NICKEL, Coin.PENNY };
        for (Coin coin : coins) {
            int need = amount / coin.getValue();
            int have = coinStock.getOrDefault(coin, 0);
            int use = Math.min(need, have);
            if (use > 0) {
                toReturn.put(coin, use);
                amount -= use * coin.getValue();
            }
        }
        if (amount != 0) return false;               // không đủ tiền lẻ -> thất bại
        toReturn.forEach((c, n) -> coinStock.merge(c, -n, Integer::sum));
        return true;
    }
}
```

### 5.2. Thêm trạng thái mới (vd bảo trì)

Nhờ State Pattern, thêm `MaintenanceState` chỉ là viết một class mới implement `State` — từ chối mọi thao tác của khách, nhưng cho admin nạp hàng. Không sửa các state cũ:

```java
public class MaintenanceState implements State {
    private final VendingMachine machine;
    public MaintenanceState(VendingMachine machine) { this.machine = machine; }

    @Override public void insertCoin(Coin coin) {
        System.out.println("Máy đang bảo trì.");
        machine.returnChange(coin.getValue());        // trả lại ngay nếu ai đó bỏ tiền
    }
    @Override public void selectProduct(String code) { System.out.println("Máy đang bảo trì."); }
    @Override public void dispense()                 { System.out.println("Máy đang bảo trì."); }
    @Override public void refund()                   { System.out.println("Máy đang bảo trì."); }
}
```

`VendingMachine` thêm hai thao tác cho admin để vào/ra chế độ bảo trì:

```java
public void enterMaintenance() { setState(maintenanceState); }
public void exitMaintenance()  { setState(idleState); }
```

> **Design choice:** `MaintenanceState` chặn toàn bộ thao tác khách ở **một chỗ** — không phải rắc `if (maintenance) return;` vào từng phương thức của các state khác. Đây chính là lợi ích lớn nhất của State Pattern khi số trạng thái tăng, giống `MaintenanceState` ở bài Elevator.

### 5.3. Thêm phương thức thanh toán (thẻ, ví)

Hiện tại chỉ có tiền xu. Muốn thêm thẻ/ví, dùng **Strategy Pattern**: một interface `PaymentMethod` với các cài đặt khác nhau. Máy ủy thác việc thu tiền cho method hiện tại, còn logic trạng thái không đổi.

```java
public interface PaymentMethod {
    boolean collect(int amount);   // thu đúng amount; true nếu thành công
    void refund(int amount);
}

public class CoinPayment implements PaymentMethod {
    private int inserted = 0;
    public void addCoin(Coin coin) { inserted += coin.getValue(); }

    @Override public boolean collect(int amount) {
        if (inserted < amount) return false;      // chưa đủ tiền
        inserted -= amount;
        return true;
    }
    @Override public void refund(int amount) { System.out.println("Trả xu: " + amount); }
}

public class CardPayment implements PaymentMethod {
    private final CardGateway gateway;
    public CardPayment(CardGateway gateway) { this.gateway = gateway; }

    @Override public boolean collect(int amount) {
        return gateway.charge(amount);            // gọi cổng thanh toán thẻ
    }
    @Override public void refund(int amount) { gateway.refund(amount); }
}
```

`HasMoneyState.selectProduct` khi đó gọi `paymentMethod.collect(price)` thay vì so `balance` trực tiếp — máy không cần biết khách trả bằng xu hay thẻ:

```java
if (paymentMethod.collect(product.getPrice())) {
    machine.setSelectedProductCode(code);
    machine.setState(machine.getDispenseState());
    machine.dispense();
}
```

> **Design choice:** Trừu tượng hóa việc thu tiền sau `PaymentMethod` giúp thêm ví QR, NFC... chỉ là một cài đặt mới — các state không đổi. State Pattern quản lý *luồng*, Strategy Pattern quản lý *cách thu tiền*; hai pattern phối hợp mà không giẫm chân nhau.

### 5.4. An toàn luồng (thread safety)

Một máy vật lý thường phục vụ một người một lúc, nên State Pattern đơn luồng là đủ. Nhưng nếu mô hình hóa nhiều luồng (nhiều nút cùng bấm, hoặc test đồng thời), việc đổi trạng thái phải được đồng bộ để tránh nhả hai hàng cho một lần trả tiền. Đơn giản nhất là `synchronized` các thao tác public của `VendingMachine`:

```java
public synchronized void insertCoin(Coin coin)      { currentState.insertCoin(coin); }
public synchronized void selectProduct(String code) { currentState.selectProduct(code); }
public synchronized void dispense()                 { currentState.dispense(); }
public synchronized void refund()                   { currentState.refund(); }
```

Vì mọi thao tác đi qua một khóa chung của máy, không thể có hai luồng cùng đọc `balance` rồi cùng nhả hàng.

### 5.5. Nhả hàng nguyên tử với tồn kho

Ngay cả khi các thao tác của máy đã `synchronized`, bước "kiểm tra còn hàng → trừ kho" trong `Inventory` cũng nên nguyên tử để dùng lại được ở ngữ cảnh nhiều máy chia sẻ kho (vending machine ảo, hoặc kho trung tâm):

```java
// trong Inventory: kiểm tra + trừ trong một khối, trả về false nếu hết hàng
public synchronized boolean tryDispense(String code) {
    int qty = stock.getOrDefault(code, 0);
    if (qty <= 0) return false;
    stock.put(code, qty - 1);
    return true;
}
```

`DispenseState.dispense` gọi `tryDispense` và chỉ nhả khi thành công — nếu ai đó vừa mua mất hàng cuối, máy hoàn tiền thay vì nhả rỗng.

> **Design choice:** Đây đúng là mẫu "kiểm tra rồi chiếm" nguyên tử xuất hiện ở seat locking (Movie), cấp ô (Locker), trừ kho (Grocery), giữ slot bàn (Restaurant). Với một máy đơn luồng thì không bắt buộc, nhưng nêu ra cho thấy bạn nhận diện được race condition và biết cách phòng — điều interviewer đánh giá cao.

---

## 6. Kiến trúc tổng thể: Clean Architecture + DDD

Phần 1–5 ở trên là một buổi phỏng vấn OOD điển hình: gói gọn trong vài class, `VendingMachine` giữ luôn cả state, cả tồn kho, in thẳng kết quả ra console. Đó là câu trả lời đúng cho 45 phút phỏng vấn. Nhưng để chạy như một hệ thống thật — máy khởi động lại vẫn nhớ trạng thái, nhiều máy cùng vận hành, có app di động và admin portal gọi vào — ta cần:

- **Lưu trạng thái xuống DB** thay vì giữ trong bộ nhớ một instance Java.
- **Expose thao tác qua Controller/API** thay vì gọi method trực tiếp.
- **Tách lớp (layering)** để domain logic không phụ thuộc DB cụ thể hay giao thức HTTP cụ thể — dễ test, dễ đổi hạ tầng.

Từ mục 6 trở đi, thiết kế được nâng lên **Clean Architecture** (4 lớp đồng tâm) kết hợp **DDD tactical patterns** (Aggregate, Value Object, Repository), nhưng lõi nghiệp vụ vẫn là **State Pattern** ở mục 2–4 — không vứt bỏ gì, chỉ đặt nó vào đúng vị trí trong một hệ thống lớn hơn.

```mermaid
flowchart TB
    subgraph Presentation["Presentation Layer"]
        C1["VendingMachineController"]
        C2["AdminController"]
    end
    subgraph Application["Application Layer"]
        UC["Use Cases: InsertCoin, SelectProduct, Cancel, Restock, CollectCash..."]
    end
    subgraph Domain["Domain Layer (không phụ thuộc gì cả)"]
        D1["VendingMachine / Inventory / CashBox / Transaction (Aggregates, State Pattern, Value Objects)"]
        D2["Repository Ports (interface)"]
    end
    subgraph Infrastructure["Infrastructure Layer"]
        R1["MySQL Repository Impl + Mapper"]
        R2[("MySQL")]
    end

    C1 --> UC
    C2 --> UC
    UC --> D1
    UC -. "gọi qua interface" .-> D2
    R1 -. "implements" .-> D2
    R1 --> R2
```

> **Design choice:** Mũi tên luôn hướng vào trong. `Domain` không import bất cứ gì từ 3 lớp còn lại — nó định nghĩa các `Repository` như **interface** (port), còn `Infrastructure` mới là nơi **implement** interface đó bằng MySQL (adapter). Đây là **Dependency Inversion**: lớp ngoài phụ thuộc lớp trong, không phải ngược lại, dù luồng dữ liệu lúc chạy thì đi từ Infrastructure lên.

Cấu trúc package:

```
com.vendingmachine
├── domain
│   ├── model            # Money, ProductCode, Product, Slot, Inventory,
│   │                     # VendingMachine, CashBox, Transaction, State/...
│   └── repository        # ProductRepository, InventoryRepository,
│                         # VendingMachineRepository, CashBoxRepository,
│                         # TransactionRepository  (chỉ interface)
├── application
│   ├── usecase           # InsertCoinUseCase, SelectProductUseCase, ...
│   └── dto                # Command / Result cho từng use case
├── infrastructure
│   └── persistence
│       ├── entity        # ProductEntity, MachineEntity, SlotEntity, ...
│       ├── mapper         # Entity <-> Domain object
│       └── repository     # MySqlProductRepository, MySqlInventoryRepository, ...
└── presentation
    └── controller         # VendingMachineController, AdminController + DTO
```

---

## 7. Domain Layer (mở rộng cho hệ thống thật)

### 7.1. Value Objects: Money, ProductCode

Bản mục 4 dùng `int` (cent) và `String` (mã sản phẩm) trực tiếp — gọn cho phỏng vấn nhưng dễ lẫn đơn vị và không có chỗ đặt luật (vd "tiền không được âm"). Bọc lại thành Value Object:

```java
public final class Money {
    private final int cents;

    private Money(int cents) {
        if (cents < 0) throw new IllegalArgumentException("Money không thể âm");
        this.cents = cents;
    }

    public static Money ofCents(int cents) { return new Money(cents); }
    public static Money zero()              { return new Money(0); }

    public Money add(Money other)      { return new Money(this.cents + other.cents); }
    public Money subtract(Money other) { return new Money(this.cents - other.cents); }
    public boolean isLessThan(Money other)       { return this.cents < other.cents; }
    public boolean isGreaterOrEqual(Money other) { return this.cents >= other.cents; }
    public int toCents() { return cents; }

    @Override public boolean equals(Object o) {
        return o instanceof Money m && m.cents == this.cents;
    }
    @Override public int hashCode() { return Integer.hashCode(cents); }
}

public final class ProductCode {
    private final String value;

    public ProductCode(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Mã sản phẩm không hợp lệ");
        }
        this.value = value;
    }
    public String getValue() { return value; }

    @Override public boolean equals(Object o) {
        return o instanceof ProductCode p && p.value.equals(this.value);
    }
    @Override public int hashCode() { return value.hashCode(); }
}
```

> **Design choice:** `MachineId`, `TransactionId`, `AdminId` là các Value Object bọc định danh tương tự `ProductCode` (lược code cho gọn). Dùng VO thay vì `String`/`int` trần giúp compiler bắt lỗi truyền nhầm tham số (vd truyền `productCode` vào chỗ cần `machineId`).

### 7.2. Aggregate boundaries

Bản mục 4 gộp mọi thứ vào một `VendingMachine` cầm thẳng field `Inventory`. Khi thêm persistence, ta phải trả lời: cái gì là một **Aggregate** (đơn vị nhất quán, được load/save nguyên khối, có Repository riêng)?

| Aggregate | Aggregate Root | Vì sao tách riêng |
|---|---|---|
| **VendingMachine** | `VendingMachine` | Trạng thái vận hành sống (state, balance, sản phẩm đang chọn) — thay đổi liên tục theo từng thao tác khách |
| **Inventory** | `Inventory` (gồm các `Slot`) | Vòng đời riêng: admin restock độc lập với việc khách đang mua hay không; có thể dùng chung cho nhiều máy trong tương lai |
| **CashBox** | `CashBox` | Admin thu tiền độc lập với luồng mua hàng; nhất quán riêng (tổng tiền theo từng mệnh giá) |
| **Transaction** | `Transaction` | Bản ghi lịch sử, bất biến sau khi tạo — phục vụ báo cáo/đối soát, không tham gia lại vào luồng nghiệp vụ |

> **Design choice:** Vì tách aggregate, `VendingMachine` **không còn giữ field `Inventory`/`CashBox`** như bản mục 4. Các aggregate tham chiếu nhau **bằng ID** (`MachineId`), không giữ object reference — đúng nguyên tắc DDD "một transaction chỉ commit một aggregate". Khi một thao tác cần dữ liệu từ aggregate khác (vd giá sản phẩm để so với balance), **Application layer** (mục 8) đọc aggregate đó rồi truyền **giá trị** (không phải object) vào domain method. Đây là khác biệt quan trọng nhất giữa bản "một file" và bản "hệ thống thật".

### 7.3. VendingMachine aggregate (State Pattern, không còn I/O trực tiếp)

Hai thay đổi so với mục 4:
1. `State` không `System.out.println` nữa — domain không được phép làm I/O. Mỗi thao tác trả về `OperationResult` (dữ liệu), lớp ngoài (Controller) mới quyết định hiển thị thế nào.
2. `selectProduct` nhận `price`/`inStock` dưới dạng **giá trị** do Application layer truyền vào, thay vì tự gọi `inventory.isAvailable(code)`.

```java
public class OperationResult {
    public enum Status { OK, DISPENSED, INSUFFICIENT_FUNDS, OUT_OF_STOCK, INVALID_STATE }

    private final Status status;
    private final Money changeDue;   // chỉ có giá trị khi status == DISPENSED

    private OperationResult(Status status, Money changeDue) {
        this.status = status;
        this.changeDue = changeDue;
    }

    public static OperationResult ok()                    { return new OperationResult(Status.OK, null); }
    public static OperationResult dispensed(Money change)  { return new OperationResult(Status.DISPENSED, change); }
    public static OperationResult error(Status status)     { return new OperationResult(status, null); }

    public Status getStatus()   { return status; }
    public Money getChangeDue() { return changeDue; }
}

public interface State {
    OperationResult insertCoin(Coin coin);
    OperationResult selectProduct(ProductCode code, Money price, boolean inStock);
    OperationResult refund();
}
```

`VendingMachine` — bỏ field `Inventory`, thêm khả năng **rehydrate** từ dữ liệu đã lưu (khác bản mục 4 luôn khởi tạo mới ở `IdleState`):

```java
public class VendingMachine {
    private final MachineId id;
    private final State idleState        = new IdleState(this);
    private final State hasMoneyState    = new HasMoneyState(this);
    private final State dispenseState    = new DispenseState(this);
    private final State maintenanceState = new MaintenanceState(this);

    private State currentState;
    private Money balance;
    private ProductCode selectedProductCode;

    // Factory dùng khi khởi tạo máy mới, tinh khôi
    public static VendingMachine newMachine(MachineId id) {
        VendingMachine m = new VendingMachine(id);
        m.currentState = m.idleState;
        m.balance = Money.zero();
        return m;
    }

    // Factory dùng khi load lại từ DB — khôi phục ĐÚNG trạng thái đã lưu,
    // không phải luôn reset về Idle
    public static VendingMachine rehydrate(MachineId id, MachineStatus status,
                                            Money balance, ProductCode selectedCode) {
        VendingMachine m = new VendingMachine(id);
        m.currentState = m.stateFor(status);
        m.balance = balance;
        m.selectedProductCode = selectedCode;
        return m;
    }

    private VendingMachine(MachineId id) { this.id = id; }

    private State stateFor(MachineStatus status) {
        return switch (status) {
            case IDLE -> idleState;
            case HAS_MONEY -> hasMoneyState;
            case DISPENSING -> dispenseState;
            case MAINTENANCE -> maintenanceState;
        };
    }

    public OperationResult insertCoin(Coin coin) { return currentState.insertCoin(coin); }
    public OperationResult selectProduct(ProductCode code, Money price, boolean inStock) {
        return currentState.selectProduct(code, price, inStock);
    }
    public OperationResult refund() { return currentState.refund(); }

    // Dùng bởi các State, và bởi Mapper khi lưu xuống DB
    void addBalance(Money amount) { this.balance = this.balance.add(amount); }
    void resetBalance()           { this.balance = Money.zero(); }
    Money getBalanceInternal()    { return balance; }
    void setState(State s)        { this.currentState = s; }
    void setSelectedProductCode(ProductCode c) { this.selectedProductCode = c; }
    ProductCode getSelectedProductCode()       { return selectedProductCode; }

    public MachineId getId()  { return id; }
    public Money getBalance() { return balance; }
    public MachineStatus getStatusForPersistence() {
        if (currentState == idleState) return MachineStatus.IDLE;
        if (currentState == hasMoneyState) return MachineStatus.HAS_MONEY;
        if (currentState == dispenseState) return MachineStatus.DISPENSING;
        return MachineStatus.MAINTENANCE;
    }

    State getIdleState() { return idleState; }
    State getHasMoneyState() { return hasMoneyState; }
    State getDispenseState() { return dispenseState; }
}
```

`HasMoneyState` (rút gọn, đủ thể hiện thay đổi so với mục 4.6):

```java
public class HasMoneyState implements State {
    private final VendingMachine machine;
    public HasMoneyState(VendingMachine machine) { this.machine = machine; }

    @Override public OperationResult insertCoin(Coin coin) {
        machine.addBalance(Money.ofCents(coin.getValue()));
        return OperationResult.ok();
    }

    @Override public OperationResult selectProduct(ProductCode code, Money price, boolean inStock) {
        if (!inStock) return OperationResult.error(OperationResult.Status.OUT_OF_STOCK);
        if (machine.getBalanceInternal().isLessThan(price)) {
            return OperationResult.error(OperationResult.Status.INSUFFICIENT_FUNDS);
        }
        machine.setSelectedProductCode(code);
        machine.setState(machine.getDispenseState());
        Money change = machine.getBalanceInternal().subtract(price);
        machine.resetBalance();
        machine.setState(machine.getIdleState());
        machine.setSelectedProductCode(null);
        return OperationResult.dispensed(change);
    }

    @Override public OperationResult refund() {
        machine.setState(machine.getIdleState());
        Money refunded = machine.getBalanceInternal();
        machine.resetBalance();
        return OperationResult.dispensed(refunded); // tái dùng field changeDue để trả số tiền hoàn
    }
}
```

> **Design choice:** `selectProduct` giờ **không còn tự trừ kho hay tự tính tiền lẻ từ CashBox** — nó chỉ quyết định "có đủ điều kiện nhả hàng không" dựa trên `price`/`inStock` được truyền vào, rồi trả về `changeDue`. Việc trừ kho (`Inventory`) và rút tiền lẻ (`CashBox`) là thao tác trên **aggregate khác**, do **Application layer** thực hiện sau khi nhận `OperationResult.DISPENSED` (mục 8.2) — không để một aggregate tự ý sửa aggregate khác. `IdleState`/`DispenseState`/`MaintenanceState` chuyển đổi tương tự, chỉ khác ở việc trả `OperationResult.error(INVALID_STATE)` thay vì `println` cho các thao tác không hợp lệ ở trạng thái đó.

### 7.4. Inventory, CashBox, Transaction (aggregate còn lại)

```java
public class Inventory {
    private final Map<ProductCode, Product> products = new HashMap<>();
    private final Map<ProductCode, Integer> stock = new HashMap<>();

    public void restock(ProductCode code, Product product, int quantity) {
        products.put(code, product);
        stock.merge(code, quantity, Integer::sum);
    }
    public boolean isAvailable(ProductCode code) { return stock.getOrDefault(code, 0) > 0; }
    public Optional<Product> findProduct(ProductCode code) { return Optional.ofNullable(products.get(code)); }
    public void reduceStock(ProductCode code) { stock.computeIfPresent(code, (k, qty) -> qty - 1); }
    public Map<ProductCode, Integer> snapshotStock() { return Map.copyOf(stock); } // dùng khi lưu xuống DB
}

public class CashBox {
    private final Map<Coin, Integer> denominationStock;
    public CashBox(Map<Coin, Integer> denominationStock) { this.denominationStock = new HashMap<>(denominationStock); }

    public boolean canMakeChange(Money amount) { return tryBuildChange(amount) != null; }

    public Map<Coin, Integer> withdrawChange(Money amount) {
        Map<Coin, Integer> plan = tryBuildChange(amount);
        if (plan == null) throw new IllegalStateException("Không đủ tiền lẻ");
        plan.forEach((c, n) -> denominationStock.merge(c, -n, Integer::sum));
        return plan;
    }

    public void deposit(Coin coin) { denominationStock.merge(coin, 1, Integer::sum); }

    // Rút toàn bộ, giữ lại một lượng tối thiểu để còn trả thừa cho khách sau đó
    public Money collectAll(Map<Coin, Integer> reserveMinimum) {
        int collectedCents = 0;
        for (Coin coin : Coin.values()) {
            int have = denominationStock.getOrDefault(coin, 0);
            int keep = reserveMinimum.getOrDefault(coin, 0);
            int take = Math.max(0, have - keep);
            collectedCents += take * coin.getValue();
            denominationStock.merge(coin, -take, Integer::sum);
        }
        return Money.ofCents(collectedCents);
    }

    private Map<Coin, Integer> tryBuildChange(Money amount) {
        int remaining = amount.toCents();
        Map<Coin, Integer> plan = new HashMap<>();
        for (Coin coin : new Coin[]{Coin.QUARTER, Coin.DIME, Coin.NICKEL, Coin.PENNY}) {
            int have = denominationStock.getOrDefault(coin, 0);
            int use = Math.min(remaining / coin.getValue(), have);
            if (use > 0) { plan.put(coin, use); remaining -= use * coin.getValue(); }
        }
        return remaining == 0 ? plan : null;
    }

    public Map<Coin, Integer> snapshot() { return Map.copyOf(denominationStock); }
}

public class Transaction {
    public enum Status { COMPLETED, REFUNDED, FAILED_NO_CHANGE }

    private final TransactionId id;
    private final MachineId machineId;
    private final ProductCode productCode;
    private final Money amountPaid;
    private final Money change;
    private final Status status;
    private final Instant createdAt;

    private Transaction(TransactionId id, MachineId machineId, ProductCode productCode,
                         Money amountPaid, Money change, Status status, Instant createdAt) {
        this.id = id; this.machineId = machineId; this.productCode = productCode;
        this.amountPaid = amountPaid; this.change = change; this.status = status; this.createdAt = createdAt;
    }

    public static Transaction completed(MachineId machineId, ProductCode code, Money price, Money change) {
        return new Transaction(TransactionId.generate(), machineId, code, price, change, Status.COMPLETED, Instant.now());
    }
    public static Transaction failedNoChange(MachineId machineId, ProductCode code, Money amountPaid) {
        return new Transaction(TransactionId.generate(), machineId, code, amountPaid, Money.zero(), Status.FAILED_NO_CHANGE, Instant.now());
    }
    // getters...
}
```

> **Design choice:** `Transaction` không có setter, chỉ có factory method tĩnh — đúng tinh thần bản ghi bất biến: một giao dịch đã xảy ra thì không sửa được, chỉ có thể tạo bản ghi mới (vd một `Transaction` khác với status `REFUNDED`).

### 7.5. Repository ports (interface trong domain)

```java
public interface VendingMachineRepository {
    VendingMachine findById(MachineId id);
    void save(VendingMachine machine);
}
public interface InventoryRepository {
    Inventory findByMachineId(MachineId machineId);
    void save(MachineId machineId, Inventory inventory);
}
public interface CashBoxRepository {
    CashBox findByMachineId(MachineId machineId);
    void save(MachineId machineId, CashBox cashBox);
}
public interface TransactionRepository {
    void save(Transaction transaction);
    List<Transaction> findByMachineId(MachineId machineId);
}
public interface AdminActionLogRepository {
    void save(AdminActionLog log);
}
```

> **Design choice:** Đây là **port** theo Clean Architecture — domain định nghĩa "tôi cần gì" (interface), không biết và không quan tâm MySQL hay bất kỳ hạ tầng nào implement nó. Nhờ vậy domain test được bằng in-memory fake, không cần DB thật.

---

## 8. Application Layer: Use Cases

Application layer **điều phối**, không chứa business rule (rule nằm ở domain). Vai trò của nó:
1. Load đúng aggregate cần thiết qua Repository.
2. Gọi domain method để lấy quyết định.
3. Quyết định ranh giới **transaction DB** — khi một thao tác phải sửa nhiều aggregate cùng lúc (vd chọn sản phẩm sửa cả `VendingMachine`, `Inventory`, `CashBox`, `Transaction`), Use Case là nơi bọc tất cả trong một transaction SQL (đánh dấu bằng comment ở đây vì giữ code framework-agnostic; nếu dùng Spring, đây chính là nơi đặt `@Transactional`).
4. Trả `Result` cho lớp Presentation — không lộ domain object ra ngoài.

### 8.1. InsertCoinUseCase, CancelTransactionUseCase (chỉ chạm 1 aggregate)

```java
public record InsertCoinCommand(MachineId machineId, Coin coin) {}
public record InsertCoinResult(OperationResult.Status status, int balanceCents) {}

public class InsertCoinUseCase {
    private final VendingMachineRepository machineRepo;
    public InsertCoinUseCase(VendingMachineRepository machineRepo) { this.machineRepo = machineRepo; }

    public InsertCoinResult execute(InsertCoinCommand cmd) {
        VendingMachine machine = machineRepo.findById(cmd.machineId());
        OperationResult result = machine.insertCoin(cmd.coin());
        machineRepo.save(machine);                       // 1 aggregate -> 1 transaction ngắn
        return new InsertCoinResult(result.getStatus(), machine.getBalance().toCents());
    }
}

public class CancelTransactionUseCase {
    private final VendingMachineRepository machineRepo;
    public CancelTransactionUseCase(VendingMachineRepository machineRepo) { this.machineRepo = machineRepo; }

    public OperationResult execute(MachineId machineId) {
        VendingMachine machine = machineRepo.findById(machineId);
        OperationResult result = machine.refund();
        machineRepo.save(machine);
        return result;
    }
}
```

### 8.2. SelectProductUseCase (điều phối nhiều aggregate — phần quan trọng nhất)

```java
public record SelectProductCommand(MachineId machineId, ProductCode productCode) {}

public class SelectProductUseCase {
    private final VendingMachineRepository machineRepo;
    private final InventoryRepository inventoryRepo;
    private final CashBoxRepository cashBoxRepo;
    private final TransactionRepository transactionRepo;

    // constructor injection...

    public SelectProductResult execute(SelectProductCommand cmd) {
        VendingMachine machine = machineRepo.findById(cmd.machineId());
        Inventory inventory   = inventoryRepo.findByMachineId(cmd.machineId());
        CashBox cashBox       = cashBoxRepo.findByMachineId(cmd.machineId());

        Optional<Product> product = inventory.findProduct(cmd.productCode());
        boolean inStock = product.isPresent() && inventory.isAvailable(cmd.productCode());
        if (!inStock) {
            return SelectProductResult.error(OperationResult.Status.OUT_OF_STOCK);
        }
        Money price = product.get().getPrice();

        if (machine.getBalance().isLessThan(price)) {
            return SelectProductResult.error(OperationResult.Status.INSUFFICIENT_FUNDS);
        }

        // Kiểm tra khả năng trả thừa TRƯỚC khi commit gì cả (nguyên tắc ở mục 5.1)
        Money prospectiveChange = machine.getBalance().subtract(price);
        if (!cashBox.canMakeChange(prospectiveChange)) {
            machine.refund();                              // hoàn tiền, không đụng tới kho
            machineRepo.save(machine);
            transactionRepo.save(Transaction.failedNoChange(cmd.machineId(), cmd.productCode(), machine.getBalance()));
            return SelectProductResult.error(OperationResult.Status.OUT_OF_STOCK); // hoặc mã NO_CHANGE_AVAILABLE riêng
        }

        // --- Mọi điều kiện đã thỏa: commit đồng thời trên cả 4 aggregate ---
        // BEGIN TRANSACTION (SQL)
        OperationResult result = machine.selectProduct(cmd.productCode(), price, true);
        inventory.reduceStock(cmd.productCode());
        Map<Coin, Integer> changeCoins = cashBox.withdrawChange(prospectiveChange);

        machineRepo.save(machine);
        inventoryRepo.save(cmd.machineId(), inventory);
        cashBoxRepo.save(cmd.machineId(), cashBox);
        transactionRepo.save(Transaction.completed(cmd.machineId(), cmd.productCode(), price, result.getChangeDue()));
        // COMMIT TRANSACTION (SQL)

        return SelectProductResult.dispensed(cmd.productCode(), changeCoins);
    }
}
```

> **Design choice:** Đây chính là nơi "nối" các aggregate lại — điều mà domain layer cố tình **không** tự làm. Nếu `withdrawChange` hay bất kỳ bước `save` nào ném lỗi giữa chừng, transaction SQL rollback toàn bộ 4 bảng — tránh tình trạng trừ kho nhưng không ghi giao dịch, hoặc nhả hàng nhưng không trừ tiền lẻ.

### 8.3. RestockUseCase, CollectCashUseCase, ToggleMaintenanceUseCase (nghiệp vụ admin)

```java
public class RestockUseCase {
    private final InventoryRepository inventoryRepo;
    private final AdminActionLogRepository logRepo;

    public void execute(MachineId machineId, ProductCode code, Product product, int quantity, AdminId adminId) {
        Inventory inventory = inventoryRepo.findByMachineId(machineId);
        inventory.restock(code, product, quantity);
        inventoryRepo.save(machineId, inventory);
        logRepo.save(AdminActionLog.restock(machineId, adminId, code, quantity));
    }
}

public class CollectCashUseCase {
    private final CashBoxRepository cashBoxRepo;
    private final AdminActionLogRepository logRepo;

    public Money execute(MachineId machineId, Map<Coin, Integer> reserveMinimum, AdminId adminId) {
        CashBox cashBox = cashBoxRepo.findByMachineId(machineId);
        Money collected = cashBox.collectAll(reserveMinimum);
        cashBoxRepo.save(machineId, cashBox);
        logRepo.save(AdminActionLog.collectCash(machineId, adminId, collected));
        return collected;
    }
}

public class ToggleMaintenanceUseCase {
    private final VendingMachineRepository machineRepo;
    private final AdminActionLogRepository logRepo;

    public void enter(MachineId machineId, AdminId adminId) {
        VendingMachine machine = machineRepo.findById(machineId);
        machine.enterMaintenance();
        machineRepo.save(machine);
        logRepo.save(AdminActionLog.enterMaintenance(machineId, adminId));
    }
    public void exit(MachineId machineId, AdminId adminId) {
        VendingMachine machine = machineRepo.findById(machineId);
        machine.exitMaintenance();
        machineRepo.save(machine);
        logRepo.save(AdminActionLog.exitMaintenance(machineId, adminId));
    }
}
```

---

## 9. Infrastructure Layer: Persistence (MySQL)

### 9.1. Thiết kế bảng (DDL)

```sql
CREATE TABLE product (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    code         VARCHAR(10)  NOT NULL UNIQUE,
    name         VARCHAR(100) NOT NULL,
    price_cents  INT          NOT NULL
);

CREATE TABLE machine (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    location               VARCHAR(200),
    status                 VARCHAR(20) NOT NULL,   -- IDLE | HAS_MONEY | DISPENSING | MAINTENANCE
    balance_cents          INT         NOT NULL DEFAULT 0,
    selected_product_code  VARCHAR(10) NULL,
    version                INT         NOT NULL DEFAULT 0   -- optimistic locking
);

CREATE TABLE slot (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    machine_id  BIGINT NOT NULL,
    product_id  BIGINT NOT NULL,
    quantity    INT    NOT NULL,
    FOREIGN KEY (machine_id) REFERENCES machine(id),
    FOREIGN KEY (product_id) REFERENCES product(id),
    UNIQUE KEY uq_machine_product (machine_id, product_id)
);

CREATE TABLE cash_box_entry (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    machine_id          BIGINT NOT NULL,
    denomination_cents  INT    NOT NULL,   -- 1, 5, 10, 25
    quantity            INT    NOT NULL,
    FOREIGN KEY (machine_id) REFERENCES machine(id),
    UNIQUE KEY uq_machine_denom (machine_id, denomination_cents)
);

CREATE TABLE transaction (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    machine_id          BIGINT      NOT NULL,
    product_code        VARCHAR(10) NOT NULL,
    amount_paid_cents   INT         NOT NULL,
    change_cents        INT         NOT NULL,
    status              VARCHAR(20) NOT NULL,   -- COMPLETED | REFUNDED | FAILED_NO_CHANGE
    created_at          DATETIME    NOT NULL,
    FOREIGN KEY (machine_id) REFERENCES machine(id)
);

CREATE TABLE admin_action_log (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    machine_id   BIGINT      NOT NULL,
    admin_id     VARCHAR(50) NOT NULL,
    action_type  VARCHAR(30) NOT NULL,   -- RESTOCK | COLLECT_CASH | ENTER_MAINTENANCE | EXIT_MAINTENANCE
    details      TEXT,
    created_at   DATETIME    NOT NULL,
    FOREIGN KEY (machine_id) REFERENCES machine(id)
);
```

> **Design choice:** `machine.version` là cột **optimistic locking** — khi `MySqlVendingMachineRepository.save()` update, câu lệnh kèm `WHERE id = ? AND version = ?`; nếu 0 dòng bị ảnh hưởng nghĩa là có request khác đã sửa máy này trước, Use Case ném lỗi conflict thay vì âm thầm ghi đè. Đây là bản DB-level của vấn đề **thread safety** đã bàn ở mục 5.4 — lúc đó khóa `synchronized` trong 1 JVM, giờ nhiều instance/nhiều pod cùng truy cập 1 DB nên cần khóa ở tầng dữ liệu.

### 9.2. Persistence Entity (POJO ánh xạ 1-1 với bảng)

```java
// Không phụ thuộc framework — nếu dùng JPA thật, thêm @Entity/@Table/@Column tương ứng.
public class MachineEntity {
    public Long id;
    public String location;
    public String status;
    public int balanceCents;
    public String selectedProductCode;
    public int version;
}

public class ProductEntity {
    public Long id;
    public String code;
    public String name;
    public int priceCents;
}

public class SlotEntity {
    public Long id;
    public Long machineId;
    public Long productId;
    public int quantity;
}

public class CashBoxEntryEntity {
    public Long id;
    public Long machineId;
    public int denominationCents;
    public int quantity;
}

public class TransactionEntity {
    public Long id;
    public Long machineId;
    public String productCode;
    public int amountPaidCents;
    public int changeCents;
    public String status;
    public Instant createdAt;
}

public class AdminActionLogEntity {
    public Long id;
    public Long machineId;
    public String adminId;
    public String actionType;
    public String details;
    public Instant createdAt;
}
```

### 9.3. Mapper (Entity <-> Domain Aggregate)

```java
public class VendingMachineMapper {
    public static VendingMachine toDomain(MachineEntity e) {
        MachineStatus status = MachineStatus.valueOf(e.status);
        ProductCode selected = e.selectedProductCode == null ? null : new ProductCode(e.selectedProductCode);
        return VendingMachine.rehydrate(new MachineId(e.id), status, Money.ofCents(e.balanceCents), selected);
    }
    public static MachineEntity toEntity(VendingMachine m, int expectedVersion) {
        MachineEntity e = new MachineEntity();
        e.id = m.getId().value();
        e.status = m.getStatusForPersistence().name();
        e.balanceCents = m.getBalance().toCents();
        e.selectedProductCode = m.getSelectedProductCode() == null ? null : m.getSelectedProductCode().getValue();
        e.version = expectedVersion;
        return e;
    }
}

public class InventoryMapper {
    public static Inventory toDomain(List<SlotEntity> slots, List<ProductEntity> products) {
        Inventory inventory = new Inventory();
        Map<Long, ProductEntity> byId = products.stream().collect(Collectors.toMap(p -> p.id, p -> p));
        for (SlotEntity slot : slots) {
            ProductEntity pe = byId.get(slot.productId);
            Product product = new Product(new ProductCode(pe.code), pe.name, Money.ofCents(pe.priceCents));
            inventory.restock(product.getCode(), product, slot.quantity);
        }
        return inventory;
    }
}
```

> **Design choice:** Mapper là ranh giới duy nhất "biết" cả hai phía. Domain object (`VendingMachine`, `Inventory`) không bao giờ có annotation hay field kiểu DB — giữ domain thuần nghiệp vụ, đổi ORM/đổi DB chỉ sửa lớp Infrastructure.

### 9.4. Repository implementation (pseudocode SQL, không khai báo connection)

```java
public class MySqlVendingMachineRepository implements VendingMachineRepository {
    // JdbcTemplate/EntityManager được truyền vào qua constructor ở composition root,
    // không khai báo DataSource/connection ở đây theo đúng phạm vi bài viết.

    @Override
    public VendingMachine findById(MachineId id) {
        // SELECT id, status, balance_cents, selected_product_code, version
        // FROM machine WHERE id = ?
        MachineEntity entity = /* map ResultSet -> MachineEntity */ null;
        return VendingMachineMapper.toDomain(entity);
    }

    @Override
    public void save(VendingMachine machine) {
        // UPDATE machine SET status=?, balance_cents=?, selected_product_code=?, version=version+1
        // WHERE id=? AND version=?
        // Nếu 0 dòng ảnh hưởng -> ném OptimisticLockException
    }
}

public class MySqlInventoryRepository implements InventoryRepository {
    @Override
    public Inventory findByMachineId(MachineId machineId) {
        // SELECT s.*, p.* FROM slot s JOIN product p ON p.id = s.product_id WHERE s.machine_id = ?
        return InventoryMapper.toDomain(/* slots */ List.of(), /* products */ List.of());
    }

    @Override
    public void save(MachineId machineId, Inventory inventory) {
        // UPSERT từng slot: INSERT ... ON DUPLICATE KEY UPDATE quantity = ?
        // dựa trên inventory.snapshotStock()
    }
}
```

> **Design choice:** Đúng phạm vi yêu cầu, phần này chỉ thiết kế entity/SQL ở mức khai báo — không đưa `DataSource`, connection pool hay transaction manager cụ thể vào, vì đó là chi tiết hạ tầng có thể đổi (JDBC thuần, JPA, MyBatis...) mà không ảnh hưởng domain/application layer phía trên.

---

## 10. Presentation Layer: Controllers

Nguyên tắc quan trọng nhất: **Controller chỉ phụ thuộc Application layer (Use Case + DTO)**, không bao giờ import trực tiếp domain object (`VendingMachine`, `Inventory`...) hay Repository/Infrastructure. Controller chịu trách nhiệm: nhận request, map sang Command, gọi Use Case, map Result sang Response.

```java
// --- DTO cho request/response ---
public record InsertCoinRequest(String coinType) {}
public record InsertCoinResponse(String status, int balanceCents) {}

public record SelectProductRequest(String productCode) {}
public record SelectProductResponse(String status, String productCode, Map<String, Integer> changeCoins) {}

public record MachineStatusResponse(String status, int balanceCents, String selectedProductCode) {}

// --- Customer-facing controller ---
public class VendingMachineController {
    private final InsertCoinUseCase insertCoinUseCase;
    private final SelectProductUseCase selectProductUseCase;
    private final CancelTransactionUseCase cancelUseCase;
    private final GetMachineStatusUseCase statusUseCase;

    // constructor injection...

    // POST /machines/{machineId}/coins
    public InsertCoinResponse insertCoin(String machineId, InsertCoinRequest request) {
        var result = insertCoinUseCase.execute(
            new InsertCoinCommand(new MachineId(machineId), Coin.valueOf(request.coinType())));
        return new InsertCoinResponse(result.status().name(), result.balanceCents());
    }

    // POST /machines/{machineId}/selection
    public SelectProductResponse selectProduct(String machineId, SelectProductRequest request) {
        var result = selectProductUseCase.execute(
            new SelectProductCommand(new MachineId(machineId), new ProductCode(request.productCode())));
        return new SelectProductResponse(result.status().name(), request.productCode(), result.changeCoins());
    }

    // POST /machines/{machineId}/cancel
    public void cancel(String machineId) {
        cancelUseCase.execute(new MachineId(machineId));
    }

    // GET /machines/{machineId}/status
    public MachineStatusResponse getStatus(String machineId) {
        return statusUseCase.execute(new MachineId(machineId));
    }
}

// --- Admin-facing controller ---
public class AdminController {
    private final RestockUseCase restockUseCase;
    private final CollectCashUseCase collectCashUseCase;
    private final ToggleMaintenanceUseCase maintenanceUseCase;

    // constructor injection...

    // POST /admin/machines/{machineId}/restock
    public void restock(String machineId, RestockRequest request, String adminId) {
        restockUseCase.execute(new MachineId(machineId), new ProductCode(request.productCode()),
            new Product(new ProductCode(request.productCode()), request.name(), Money.ofCents(request.priceCents())),
            request.quantity(), new AdminId(adminId));
    }

    // POST /admin/machines/{machineId}/collect-cash
    public CollectCashResponse collectCash(String machineId, String adminId) {
        Money collected = collectCashUseCase.execute(new MachineId(machineId), Map.of(), new AdminId(adminId));
        return new CollectCashResponse(collected.toCents());
    }

    // POST /admin/machines/{machineId}/maintenance/enter
    public void enterMaintenance(String machineId, String adminId) {
        maintenanceUseCase.enter(new MachineId(machineId), new AdminId(adminId));
    }

    // POST /admin/machines/{machineId}/maintenance/exit
    public void exitMaintenance(String machineId, String adminId) {
        maintenanceUseCase.exit(new MachineId(machineId), new AdminId(adminId));
    }
}
```

> **Design choice:** Controller **không** try/catch domain exception để hiển thị message nghiệp vụ — nó chỉ map `Status` enum sang HTTP status code (vd `INSUFFICIENT_FUNDS`/`OUT_OF_STOCK` -> 409, không tìm thấy máy -> 404) ở một exception handler chung, giữ method controller ngắn gọn, đúng việc "dịch giao thức" thay vì chứa nghiệp vụ.

---

## 11. Luồng end-to-end (Sequence Diagram)

### 11.1. Chọn sản phẩm & nhả hàng — đi qua đủ 4 lớp

```mermaid
sequenceDiagram
    participant U as User (App/Kiosk)
    participant C as VendingMachineController
    participant UC as SelectProductUseCase
    participant M as VendingMachine (domain)
    participant I as Inventory (domain)
    participant CB as CashBox (domain)
    participant DB as MySQL

    U->>C: POST /machines/1/selection {code: A1}
    C->>UC: execute(SelectProductCommand)
    UC->>DB: load machine, inventory, cash_box
    DB-->>UC: rows
    UC->>I: findProduct(A1), isAvailable(A1)
    I-->>UC: price, inStock
    UC->>M: getBalance()
    M-->>UC: balance
    UC->>CB: canMakeChange(balance - price)
    CB-->>UC: true
    UC->>M: selectProduct(A1, price, true)
    M-->>UC: OperationResult.DISPENSED(change)
    UC->>I: reduceStock(A1)
    UC->>CB: withdrawChange(change)
    UC->>DB: BEGIN, save machine/inventory/cash_box/transaction, COMMIT
    UC-->>C: SelectProductResult.dispensed(A1, changeCoins)
    C-->>U: 200 {status: DISPENSED, changeCoins}
```

### 11.2. Restock — luồng admin, chỉ chạm 1 aggregate

```mermaid
sequenceDiagram
    participant A as Admin
    participant C as AdminController
    participant UC as RestockUseCase
    participant I as Inventory (domain)
    participant DB as MySQL

    A->>C: POST /admin/machines/1/restock {code: A1, qty: 10}
    C->>UC: execute(...)
    UC->>DB: load inventory theo machineId
    DB-->>UC: slot rows
    UC->>I: restock(A1, product, 10)
    UC->>DB: upsert slot, insert admin_action_log
    UC-->>C: void
    C-->>A: 200 OK
```

---

## 12. Wrap Up

Chúng ta đã làm rõ requirements, xác định đối tượng cốt lõi, và thiết kế máy quanh **State Pattern**: `VendingMachine` là context, ba trạng thái `IdleState` / `HasMoneyState` / `DispenseState` đóng gói hành vi riêng, và việc chuyển trạng thái diễn ra rõ ràng theo từng thao tác.

Bài học quan trọng nhất là **hành vi phụ thuộc trạng thái nên được đóng gói theo trạng thái**, thay vì rải các cờ boolean và `if/switch` khắp nơi. Cùng với đó, tách `Inventory` (tồn kho) và `ChangeDispenser` (trả thừa) ra khỏi máy giúp mỗi thành phần một trách nhiệm.

Một lựa chọn thay thế là một `VendingMachine` khổng lồ với biến `status` và `switch(status)` trong mỗi phương thức — ít class hơn nhưng mỗi lần thêm trạng thái/thao tác lại phải sửa nhiều nơi, dễ sinh lỗi. Trong phỏng vấn, chỉ ra rằng State Pattern loại bỏ các `switch` này và làm cho việc mở rộng an toàn là cách ăn điểm.

---

## 7. Further Reading: Các design pattern đã dùng

**State Pattern** (hành vi): cho phép một đối tượng thay đổi hành vi khi trạng thái nội bộ của nó thay đổi, như thể nó đổi sang một class khác. Ở đây `VendingMachine` ủy thác `insertCoin`/`selectProduct`/`dispense`/`refund` cho đối tượng `State` hiện tại. Dùng khi một đối tượng có nhiều trạng thái với hành vi khác nhau và bạn muốn tránh `if/switch` dựa trên trạng thái.

**Strategy Pattern** (hành vi): đóng gói các thuật toán có thể thay thế lẫn nhau vào các class riêng. Ở phần mở rộng dùng cho `PaymentMethod` (xu, thẻ, ví). State và Strategy có cấu trúc lớp giống nhau, nhưng khác ý định: State tự chuyển đổi giữa các trạng thái theo vòng đời, còn Strategy do client chọn một lần.

**Singleton Pattern** (tạo dựng, tùy chọn): một máy vật lý thường chỉ có một instance `VendingMachine`; có thể dùng Singleton nếu muốn đảm bảo điều đó. Cân nhắc đánh đổi về khả năng test khi dùng Singleton.