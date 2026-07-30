# Design a Vending Machine

Trong chương này, chúng ta thiết kế hướng đối tượng cho một **máy bán hàng tự động (vending machine)**. Người dùng bỏ tiền vào máy, chọn một sản phẩm theo mã, máy kiểm tra đủ tiền và còn hàng rồi **nhả sản phẩm và trả tiền thừa**. Người dùng cũng có thể hủy để lấy lại tiền. Phía sau, máy phải luôn ở **một trạng thái xác định** — chưa có tiền, đã có tiền, đang nhả hàng — và mỗi trạng thái phản ứng khác nhau với cùng một thao tác.

Đây là bài toán "quốc dân" của **State Pattern**: hành vi của máy thay đổi theo trạng thái nội bộ, và ta muốn tránh một khối `if/switch` khổng lồ. Như mọi bài OOD, ta bắt đầu từ requirements.

> **Bộ tài liệu này gồm ba phần, đọc theo nhu cầu:**
>
> | Tài liệu | Trả lời câu hỏi | Dành cho |
> |---|---|---|
> | **Readme.md** (đang đọc) | **Vì sao** thiết kế như vậy — lập luận, đánh đổi, phương án đã loại | Ôn phỏng vấn OOD; hiểu lý do đằng sau mỗi quyết định |
> | **[SPEC.md](SPEC.md)** | **Xây cái gì** — yêu cầu có mã định danh, bất biến, bảng chuyển trạng thái, hợp đồng API, tiêu chí nghiệm thu | Chốt phạm vi; viết test case |
> | **[PLAN.md](PLAN.md)** | **Xây thế nào** — cây package, danh mục class, quy ước đặt tên, lộ trình 8 milestone | Bắt tay code một project hoàn chỉnh |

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

Trước khi vào class, hình dung máy chuyển trạng thái thế nào. Ký hiệu đọc là `sự kiện [điều kiện] / kết quả`; hình thoi ◇ là **điểm rẽ nhánh** — cùng một sự kiện `selectProduct` dẫn tới ba kết cục khác nhau tùy điều kiện:

```mermaid
stateDiagram-v2
    direction LR

    state "IDLE<br/>chưa có tiền" as IDLE
    state "HAS_MONEY<br/>đã có tiền, chờ chọn" as HAS_MONEY
    state "DISPENSING<br/>đang nhả hàng" as DISPENSING
    state check <<choice>>

    [*] --> IDLE

    IDLE       --> HAS_MONEY  : insertCoin / balance += coin
    HAS_MONEY  --> HAS_MONEY  : insertCoin / balance += coin

    HAS_MONEY  --> check      : selectProduct
    check      --> HAS_MONEY  : [hết hàng] / OUT_OF_STOCK
    check      --> HAS_MONEY  : [balance < price] / INSUFFICIENT_FUNDS
    check      --> DISPENSING : [còn hàng và balance >= price] / ACCEPTED

    HAS_MONEY  --> IDLE       : refund / hoàn toàn bộ balance
    DISPENSING --> IDLE       : nhả xong / DISPENSED + trả tiền thừa

    note right of check
        Rẽ nhánh, KHÔNG phải trạng thái.
        Hai nhánh lỗi quay lại HAS_MONEY:
        khách bỏ thêm tiền hoặc chọn lại.
    end note
```

**Các thao tác bị từ chối** (không vẽ trên sơ đồ để khỏi rối — xem bảng đầy đủ ở mục 14.1):

| Đang ở | Thao tác bị từ chối | Vì sao |
|---|---|---|
| `IDLE` | `selectProduct`, `refund` | Chưa có tiền thì chưa có gì để chọn hay hoàn |
| `HAS_MONEY` | — | Cả ba thao tác đều hợp lệ |
| `DISPENSING` | `insertCoin`, `selectProduct`, `refund` | Máy đang bận; hàng có thể đã rơi, không cho hủy |

> **Design choice:** `selectProduct` khi chưa đủ tiền hoặc hết hàng **không đổi trạng thái** — máy vẫn ở `HAS_MONEY`, chỉ trả về mã lỗi. Đây là chi tiết nhiều người mô hình sai (hay vẽ nhầm thành chuyển về `IDLE`, tức là nuốt luôn tiền của khách). Dùng nút rẽ nhánh ◇ thay vì ba mũi tên riêng lẻ từ `HAS_MONEY` làm rõ rằng cả ba nhánh xuất phát từ **cùng một sự kiện**, chỉ khác điều kiện.

> **Phạm vi:** Ba trạng thái là đủ cho bản phỏng vấn. Bản vận hành thật có thêm `MAINTENANCE` và tách `DISPENSING` thành hai pha (giữ chỗ → hardware xác nhận) để xử lý nhả hàng thất bại — xem sơ đồ đầy đủ ở **mục 13**.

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

Trả tiền thừa là một bài toán đổi tiền: cho số tiền thừa và **kho xu hữu hạn** đang có trong máy, tìm một tổ hợp xu cộng lại đúng bằng số tiền thừa. Điểm quan trọng interviewer hay hỏi: **nếu máy không đủ tiền lẻ để trả thừa thì sao?** Cách xử lý tốt là kiểm tra khả năng trả thừa **trước khi** nhả hàng; nếu không trả được, từ chối giao dịch và hoàn lại tiền đã bỏ, thay vì nhả hàng rồi kẹt.

#### Cạm bẫy: greedy KHÔNG đúng khi kho xu hữu hạn

Cách làm quen thuộc là greedy — lấy từ mệnh giá lớn xuống nhỏ. Với hệ tiền USD và **kho xu vô hạn**, greedy cho ra số đồng ít nhất. Nhưng máy bán hàng có kho hữu hạn, và khi đó greedy không chỉ "không tối ưu" mà còn **trả về thất bại dù thật ra trả được**:

> Cần trả **30¢**. Kho có: `QUARTER × 1`, `DIME × 3`, `NICKEL × 0`, `PENNY × 0`.
> - Greedy: lấy 1 QUARTER (25) → còn 5¢ → không còn mệnh giá nào ≤ 5 → **trả về `false`, từ chối giao dịch**.
> - Thực tế: `DIME × 3 = 30¢` ✔

Chọn sai thuật toán ở đây làm máy từ chối những giao dịch hoàn toàn hợp lệ — một lỗi nghiệp vụ im lặng, khó phát hiện qua test happy path. Đây là **bounded coin change**, phải giải bằng quy hoạch động trên số lượng có giới hạn:

```java
public class ChangeDispenser {
    private final Map<Coin, Integer> coinStock;   // mệnh giá -> số lượng còn

    /**
     * Tìm tổ hợp xu bằng đúng amount, dùng ít đồng nhất, trong giới hạn kho hiện có.
     * Trả về Optional.empty() nếu KHÔNG tồn tại tổ hợp nào.
     * dp[v] = số đồng ít nhất để tạo ra v cent; choice[v] = mệnh giá cuối cùng đã dùng.
     */
    public Optional<Map<Coin, Integer>> planChange(int amount) {
        final int INF = Integer.MAX_VALUE / 2;
        int[] dp = new int[amount + 1];
        Coin[] choice = new Coin[amount + 1];
        Arrays.fill(dp, INF);
        dp[0] = 0;

        // Duyệt từng mệnh giá, mỗi mệnh giá chỉ được dùng tối đa `have` đồng.
        for (Coin coin : Coin.values()) {
            int have = coinStock.getOrDefault(coin, 0);
            int val  = coin.getValue();
            // usedCount[v] = đã dùng bao nhiêu đồng `coin` để đạt được v -> chặn vượt tồn kho
            int[] usedCount = new int[amount + 1];
            for (int v = val; v <= amount; v++) {
                if (dp[v - val] + 1 < dp[v] && usedCount[v - val] < have) {
                    dp[v] = dp[v - val] + 1;
                    usedCount[v] = usedCount[v - val] + 1;
                    choice[v] = coin;
                }
            }
        }
        if (dp[amount] >= INF) return Optional.empty();   // không đủ tiền lẻ

        Map<Coin, Integer> plan = new HashMap<>();
        for (int v = amount; v > 0; v -= choice[v].getValue()) {
            plan.merge(choice[v], 1, Integer::sum);
        }
        return Optional.of(plan);
    }

    /** Chỉ trừ kho khi đã chắc chắn trả được — không bao giờ trừ một phần rồi fail. */
    public boolean dispenseChange(int amount) {
        Optional<Map<Coin, Integer>> plan = planChange(amount);
        if (plan.isEmpty()) return false;
        plan.get().forEach((c, n) -> coinStock.merge(c, -n, Integer::sum));
        return true;
    }
}
```

> **Implementation choice:** Tách `planChange` (thuần tính toán, không side effect) khỏi `dispenseChange` (trừ kho). Nhờ vậy Use Case có thể **hỏi trước** ("trả thừa được không?") mà không đụng vào kho xu, rồi mới commit — đúng nguyên tắc "kiểm tra khả năng trả thừa trước khi nhả hàng" ở trên. Hàm thuần cũng là hàm dễ viết property-based test nhất (mục 14.2).

> **Trade-off:** DP tốn `O(amount × |Coin|)` thời gian và `O(amount)` bộ nhớ, so với `O(|Coin|)` của greedy. Với `amount` tối đa vài trăm cent thì hoàn toàn không đáng kể. Nếu vì lý do nào đó bắt buộc dùng greedy (vd firmware siêu hạn chế), phải ghi rõ trong tài liệu rằng máy có thể từ chối giao dịch trả thừa được — và tăng lượng xu nhỏ dự trữ để giảm xác suất.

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

> **Chưa hiện thực trong bản production:** `PaymentMethod` ở mục này chỉ minh họa cho bản một-file ở mục 2–4, KHÔNG được mang vào codebase Spring/JPA thật ở mục 6 trở đi. Trong code thật, `Coin` được hardcode trực tiếp vào `MachineState` (cả 4 lớp cài đặt), `VendingMachine`, `CashBox.deposit(Coin)`, `InsertCoinUseCase`, và các enum tầng persistence. Muốn thêm một phương thức thanh toán không phải xu ngay hôm nay sẽ phải sửa toàn bộ các lớp đó cộng thêm DTO ở tầng application — khoảng 8-10 file, không phải "chỉ thêm một class mới" như mục này ngụ ý. Đây là chi phí thật, không phải một điểm trừ của thiết kế — chỉ là điều cần biết trước khi dựa vào mục này như một tuyên bố về khả năng mở rộng của hệ thống đang chạy.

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

> **Design choice — vì sao `int cents` chứ không phải `double` hay `BigDecimal`:** `double` **tuyệt đối không được dùng cho tiền** (`0.1 + 0.2 != 0.3`, sai số tích lũy qua từng phép cộng). `BigDecimal` đúng nhưng nặng và vẫn phải tự quản lý scale/rounding. Với vending machine, mọi giá trị đều là **bội số của đơn vị tiền nhỏ nhất** (1 cent) và giới hạn ở vài trăm cent — số nguyên là biểu diễn chính xác tuyệt đối, so sánh và cộng trừ không mất mát, lại rẻ. Nguyên tắc chung: lưu tiền dưới dạng **số nguyên đơn vị nhỏ nhất**, chỉ format sang dạng thập phân ở lớp Presentation.

> **Giới hạn đã biết:** `Money` ở trên là **single-currency ngầm định** (USD cent). Nếu hệ thống vận hành ở nhiều quốc gia, phải thêm field `Currency` và **chặn mọi phép toán giữa hai đơn vị tiền khác nhau** (`add`/`subtract` ném exception nếu `currency` không khớp) — nếu không, `Money.ofCents(100)` USD cộng với 100 JPY sẽ ra một con số vô nghĩa mà không ai phát hiện. Ở phạm vi bài này ta ghi rõ giả định single-currency thay vì thêm phức tạp không cần thiết; nêu được giả định và cái giá của nó quan trọng hơn là cài đặt nó.

> **Lưu ý:** `subtract` ném `IllegalArgumentException` khi kết quả âm (do constructor chặn). Đây là **chủ ý** — số dư âm là vi phạm invariant, không phải tình huống nghiệp vụ. Hệ quả: mọi caller phải `isGreaterOrEqual` trước khi trừ, đúng như `HasMoneyState.selectProduct` đang làm.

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
    public enum Status {
        OK,                    // thao tác hợp lệ, chưa kết thúc giao dịch (vd bỏ thêm xu)
        ACCEPTED,              // đủ điều kiện, máy chuyển sang DISPENSING (chưa nhả xong)
        DISPENSED,             // đã nhả hàng xong, kèm changeDue
        REFUNDED,              // đã hủy, kèm refundedAmount
        INSUFFICIENT_FUNDS,
        OUT_OF_STOCK,
        NO_CHANGE_AVAILABLE,   // đủ tiền, còn hàng, nhưng máy không trả thừa được
        DISPENSE_FAILED,       // motor kẹt / hàng không rơi -> phải hoàn tiền
        INVALID_STATE
    }

    private final Status status;
    private final Money amount;   // ý nghĩa tùy status: changeDue | refundedAmount | null

    private OperationResult(Status status, Money amount) {
        this.status = status;
        this.amount = amount;
    }

    public static OperationResult ok()                     { return new OperationResult(Status.OK, null); }
    public static OperationResult accepted()               { return new OperationResult(Status.ACCEPTED, null); }
    public static OperationResult dispensed(Money change)  { return new OperationResult(Status.DISPENSED, change); }
    public static OperationResult refunded(Money refunded) { return new OperationResult(Status.REFUNDED, refunded); }
    public static OperationResult error(Status status)     { return new OperationResult(status, null); }

    public Status getStatus() { return status; }

    /** Chỉ hợp lệ khi status == DISPENSED. */
    public Money getChangeDue() {
        if (status != Status.DISPENSED) throw new IllegalStateException("Không có changeDue ở status " + status);
        return amount;
    }
    /** Chỉ hợp lệ khi status == REFUNDED. */
    public Money getRefundedAmount() {
        if (status != Status.REFUNDED) throw new IllegalStateException("Không có refundedAmount ở status " + status);
        return amount;
    }
}

public interface State {
    OperationResult insertCoin(Coin coin);
    OperationResult selectProduct(ProductCode code, Money price, boolean inStock);
    OperationResult refund();

    /** Kết quả nhả hàng vật lý báo về từ hardware (chỉ hợp lệ ở DispenseState). */
    OperationResult confirmDispensed();
    OperationResult dispenseFailed();

    /** Mỗi state tự khai báo mã persist của nó — không so sánh reference ở ngoài. */
    MachineStatus status();
}
```

> **Design choice:** Mỗi `Status` có đúng một ý nghĩa, và getter **ném exception nếu đọc sai status** thay vì trả `null` âm thầm. Bản trước tái dùng `DISPENSED` cho cả hoàn tiền — gọi được `getChangeDue()` trên một kết quả refund mà compiler không cản, đúng loại lỗi mà Value Object sinh ra để chặn.

> **Design choice:** `State.status()` thay cho việc so sánh reference (`currentState == idleState`) ở `VendingMachine`. Mỗi state biết mã persist của chính nó — thêm state mới không phải sửa hàm nào khác, đúng tinh thần Open/Closed của State Pattern.

> **Nguyên tắc xử lý lỗi dùng xuyên suốt bài:** *lỗi nghiệp vụ dự kiến* (hết hàng, thiếu tiền, không đủ tiền lẻ) → trả về `OperationResult` để caller quyết định; *vi phạm invariant* (đọc `changeDue` của kết quả refund, `withdrawChange` khi chưa `canMakeChange`) → ném exception vì đó là bug của lập trình viên, không phải tình huống người dùng gây ra.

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
    private Money pendingPrice;          // giá đã chốt khi vào DISPENSING

    // Factory dùng khi khởi tạo máy mới, tinh khôi
    public static VendingMachine newMachine(MachineId id) {
        VendingMachine m = new VendingMachine(id);
        m.currentState = m.idleState;
        m.balance = Money.zero();
        return m;
    }

    // Factory dùng khi load lại từ DB — khôi phục ĐÚNG trạng thái đã lưu,
    // không phải luôn reset về Idle
    public static VendingMachine rehydrate(MachineId id, MachineStatus status, Money balance,
                                            ProductCode selectedCode, Money pendingPrice) {
        VendingMachine m = new VendingMachine(id);
        m.currentState = m.stateFor(status);
        m.balance = balance;
        m.selectedProductCode = selectedCode;
        m.pendingPrice = pendingPrice;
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

    // Hardware báo kết quả nhả hàng vật lý về
    public OperationResult confirmDispensed() { return currentState.confirmDispensed(); }
    public OperationResult dispenseFailed()   { return currentState.dispenseFailed(); }

    // Dùng bởi các State, và bởi Mapper khi lưu xuống DB
    void addBalance(Money amount) { this.balance = this.balance.add(amount); }
    void resetBalance()           { this.balance = Money.zero(); }
    Money getBalanceInternal()    { return balance; }
    void setState(State s)        { this.currentState = s; }
    void setSelectedProductCode(ProductCode c) { this.selectedProductCode = c; }
    ProductCode getSelectedProductCode()       { return selectedProductCode; }
    void setPendingPrice(Money p)              { this.pendingPrice = p; }
    Money getPendingPrice()                    { return pendingPrice; }

    public MachineId getId()  { return id; }
    public Money getBalance() { return balance; }

    // Mỗi state tự khai báo mã persist của nó (xem State.status() ở 7.3)
    public MachineStatus getStatusForPersistence() { return currentState.status(); }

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
        // Đủ điều kiện -> KHÓA giao dịch lại và chuyển sang DISPENSING.
        // Số dư CHƯA bị reset: nếu nhả hàng thất bại, còn nguyên tiền để hoàn cho khách.
        machine.setSelectedProductCode(code);
        machine.setPendingPrice(price);
        machine.setState(machine.getDispenseState());
        return OperationResult.accepted();
    }

    @Override public OperationResult refund() {
        Money refunded = machine.getBalanceInternal();
        machine.resetBalance();
        machine.setState(machine.getIdleState());
        return OperationResult.refunded(refunded);
    }

    @Override public OperationResult confirmDispensed() {
        return OperationResult.error(OperationResult.Status.INVALID_STATE);
    }
    @Override public OperationResult dispenseFailed() {
        return OperationResult.error(OperationResult.Status.INVALID_STATE);
    }
    @Override public MachineStatus status() { return MachineStatus.HAS_MONEY; }
}
```

`DispenseState` — trạng thái **thật**, tồn tại trong khoảng thời gian motor đang chạy:

```java
public class DispenseState implements State {
    private final VendingMachine machine;
    public DispenseState(VendingMachine machine) { this.machine = machine; }

    // Đang nhả hàng: mọi thao tác của khách đều bị từ chối
    @Override public OperationResult insertCoin(Coin coin) {
        return OperationResult.error(OperationResult.Status.INVALID_STATE);
    }
    @Override public OperationResult selectProduct(ProductCode code, Money price, boolean inStock) {
        return OperationResult.error(OperationResult.Status.INVALID_STATE);
    }
    @Override public OperationResult refund() {
        // Không cho hủy khi hàng có thể đã rơi xuống khay
        return OperationResult.error(OperationResult.Status.INVALID_STATE);
    }

    /** Hardware xác nhận hàng đã rơi -> chốt giao dịch, tính tiền thừa. */
    @Override public OperationResult confirmDispensed() {
        Money change = machine.getBalanceInternal().subtract(machine.getPendingPrice());
        machine.resetBalance();
        machine.setSelectedProductCode(null);
        machine.setPendingPrice(null);
        machine.setState(machine.getIdleState());
        return OperationResult.dispensed(change);
    }

    /** Motor kẹt / hàng không rơi -> hoàn TOÀN BỘ tiền, không tính tiền thừa. */
    @Override public OperationResult dispenseFailed() {
        Money refunded = machine.getBalanceInternal();
        machine.resetBalance();
        machine.setSelectedProductCode(null);
        machine.setPendingPrice(null);
        machine.setState(machine.getIdleState());
        return OperationResult.refunded(refunded);
    }

    @Override public MachineStatus status() { return MachineStatus.DISPENSING; }
}
```

> **Design choice:** Đây là khác biệt lớn nhất so với bản mục 4. Ở bản đó, `selectProduct` đi thẳng một mạch từ "đủ tiền" tới "đã nhả xong" — ngầm giả định nhả hàng **luôn thành công và tức thời**. Trong hệ thống thật, nhả hàng là thao tác **vật lý, mất thời gian, có thể fail** (motor kẹt, hàng treo lơ lửng). Vì vậy `DISPENSING` phải là một trạng thái được **persist trước khi kích motor**, và giao dịch chỉ chốt khi hardware báo về. Nếu bỏ qua bước này, `MachineStatus.DISPENSING` trở thành giá trị không bao giờ xuất hiện trong DB — dấu hiệu rõ ràng rằng state đó là thừa. Xem mục 13 cho luồng bồi hoàn và khôi phục sau sự cố.

> **Design choice:** `selectProduct` **không reset số dư**. Tiền của khách chỉ được "tiêu" tại `confirmDispensed()`. Giữ nguyên số dư suốt thời gian `DISPENSING` chính là thứ cho phép hoàn tiền đầy đủ khi nhả hàng thất bại — invariant "không bao giờ làm mất tiền của khách" ở mục 1.

> **Design choice:** `selectProduct` **không tự trừ kho hay tự rút tiền lẻ từ CashBox** — nó chỉ quyết định "có đủ điều kiện không" dựa trên `price`/`inStock` được truyền vào. Việc trừ kho (`Inventory`) và rút tiền lẻ (`CashBox`) là thao tác trên **aggregate khác**, do **Application layer** thực hiện (mục 8.2) — không để một aggregate tự ý sửa aggregate khác. `IdleState`/`MaintenanceState` viết tương tự, trả `INVALID_STATE` cho các thao tác không hợp lệ.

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

    public boolean canMakeChange(Money amount) { return planChange(amount).isPresent(); }

    public Map<Coin, Integer> withdrawChange(Money amount) {
        // Vi phạm invariant (caller phải canMakeChange trước) -> exception, không phải Result
        Map<Coin, Integer> plan = planChange(amount)
                .orElseThrow(() -> new IllegalStateException("Không đủ tiền lẻ để trả " + amount.toCents()));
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

    /**
     * Bounded coin change bằng quy hoạch động — KHÔNG dùng greedy.
     * Xem mục 5.1 cho phản ví dụ chứng minh greedy từ chối sai giao dịch hợp lệ.
     * Hàm thuần, không side effect -> gọi bao nhiêu lần cũng an toàn.
     */
    private Optional<Map<Coin, Integer>> planChange(Money amount) {
        return new ChangeDispenser(denominationStock).planChange(amount.toCents());
    }

    public Map<Coin, Integer> snapshot() { return Map.copyOf(denominationStock); }
}

public class Transaction {
    public enum Status { COMPLETED, REFUNDED, FAILED_NO_CHANGE, FAILED_DISPENSE }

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

    // Clock được truyền vào, KHÔNG gọi Instant.now() trực tiếp trong domain
    public static Transaction completed(MachineId machineId, ProductCode code,
                                         Money price, Money change, Clock clock) {
        return new Transaction(TransactionId.generate(), machineId, code, price, change,
                               Status.COMPLETED, clock.instant());
    }
    public static Transaction failedNoChange(MachineId machineId, ProductCode code,
                                              Money amountPaid, Clock clock) {
        return new Transaction(TransactionId.generate(), machineId, code, amountPaid, Money.zero(),
                               Status.FAILED_NO_CHANGE, clock.instant());
    }
    public static Transaction failedDispense(MachineId machineId, ProductCode code,
                                              Money amountRefunded, Clock clock) {
        return new Transaction(TransactionId.generate(), machineId, code, amountRefunded, Money.zero(),
                               Status.FAILED_DISPENSE, clock.instant());
    }
    // getters...
}
```

> **Design choice:** `Transaction` không có setter, chỉ có factory method tĩnh — đúng tinh thần bản ghi bất biến: một giao dịch đã xảy ra thì không sửa được, chỉ có thể tạo bản ghi mới (vd một `Transaction` khác với status `REFUNDED`).

> **Design choice:** Domain nhận `java.time.Clock` từ ngoài thay vì gọi `Instant.now()`. Gọi `now()` trực tiếp trong domain là một dạng **I/O ẩn**: test không kiểm soát được thời gian, không viết được test cho báo cáo theo ngày hay logic hết hạn. `Clock.systemUTC()` ở production, `Clock.fixed(...)` trong test. Cùng lý do với việc bỏ `System.out.println` khỏi domain ở 7.3.

### 7.5. Repository ports (interface trong domain)

```java
public interface VendingMachineRepository {
    Optional<VendingMachine> findById(MachineId id);
    /** @throws OptimisticLockException nếu bản ghi đã bị request khác sửa (mục 9.1) */
    void save(VendingMachine machine);
}
public interface InventoryRepository {
    Optional<Inventory> findByMachineId(MachineId machineId);
    void save(MachineId machineId, Inventory inventory);
}
public interface CashBoxRepository {
    Optional<CashBox> findByMachineId(MachineId machineId);
    void save(MachineId machineId, CashBox cashBox);
}
public interface TransactionRepository {
    void save(Transaction transaction);
    List<Transaction> findByMachineId(MachineId machineId, Instant from, Instant to);
}
public interface AdminActionLogRepository {
    void save(AdminActionLog log);
}
```

> **Design choice:** Đây là **port** theo Clean Architecture — domain định nghĩa "tôi cần gì" (interface), không biết và không quan tâm MySQL hay bất kỳ hạ tầng nào implement nó. Nhờ vậy domain test được bằng in-memory fake, không cần DB thật.

> **Design choice:** Mọi `find` trả `Optional`, không trả `null`. Nhất quán với `Inventory.findProduct` và buộc caller xử lý trường hợp không tìm thấy — Use Case sẽ `orElseThrow(MachineNotFoundException::new)` để Presentation map sang 404. Trả `null` từ repository là nguồn `NullPointerException` kinh điển ở tầng application.

> **Design choice:** `findByMachineId` của `TransactionRepository` nhận **khoảng thời gian** thay vì trả toàn bộ lịch sử. Một máy chạy vài năm có hàng chục nghìn bản ghi; một API trả về tất cả là quả bom hẹn giờ về bộ nhớ. Chữ ký method nên phản ánh cách dữ liệu thực sự được dùng (báo cáo theo ngày/tháng) — xem thêm mục 15 về partition và index.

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
        // (Bản đầy đủ còn nạp đồng xu vào CashBox — xem SPEC.md §10.2;
        //  lược ở đây để giữ ví dụ tối giản về use case một-aggregate.)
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

Vì nhả hàng là thao tác vật lý có thể fail (mục 7.3), luồng chọn sản phẩm tách làm **hai pha**:

- **Pha 1 — `SelectProductUseCase`**: kiểm tra mọi điều kiện, **giữ chỗ** (trừ kho, giữ tiền lẻ), persist trạng thái `DISPENSING`, rồi mới ra lệnh cho hardware. Tiền của khách **chưa** bị tiêu.
- **Pha 2 — `ConfirmDispenseUseCase`**: nhận kết quả từ hardware, chốt giao dịch hoặc bồi hoàn.

```java
public record SelectProductCommand(MachineId machineId, ProductCode productCode) {}

public class SelectProductUseCase {
    private final VendingMachineRepository machineRepo;
    private final InventoryRepository inventoryRepo;
    private final CashBoxRepository cashBoxRepo;
    private final TransactionRepository transactionRepo;
    private final DispenserPort dispenser;      // cổng ra hardware (mục 13.1)
    private final Clock clock;

    // constructor injection...

    public SelectProductResult execute(SelectProductCommand cmd) {
        VendingMachine machine = machineRepo.findById(cmd.machineId())
                .orElseThrow(() -> new MachineNotFoundException(cmd.machineId()));
        Inventory inventory = inventoryRepo.findByMachineId(cmd.machineId())
                .orElseThrow(() -> new MachineNotFoundException(cmd.machineId()));
        CashBox cashBox = cashBoxRepo.findByMachineId(cmd.machineId())
                .orElseThrow(() -> new MachineNotFoundException(cmd.machineId()));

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
            Money amountPaid = machine.getBalance();       // CHỤP LẠI TRƯỚC khi refund reset về 0
            machine.refund();                              // hoàn tiền, không đụng tới kho
            machineRepo.save(machine);
            transactionRepo.save(Transaction.failedNoChange(
                    cmd.machineId(), cmd.productCode(), amountPaid, clock));
            return SelectProductResult.error(OperationResult.Status.NO_CHANGE_AVAILABLE);
        }

        // --- PHA 1: giữ chỗ. Commit đồng thời trên 3 aggregate, máy vào DISPENSING ---
        // BEGIN TRANSACTION (SQL)
        OperationResult result = machine.selectProduct(cmd.productCode(), price, true); // -> ACCEPTED
        inventory.reduceStock(cmd.productCode());
        Map<Coin, Integer> changeCoins = cashBox.withdrawChange(prospectiveChange);

        machineRepo.save(machine);                         // status = DISPENSING (write-ahead)
        inventoryRepo.save(cmd.machineId(), inventory);
        cashBoxRepo.save(cmd.machineId(), cashBox);
        // COMMIT TRANSACTION (SQL)

        // Chỉ kích motor SAU khi trạng thái đã nằm an toàn trong DB.
        // Mất điện ngay lúc này -> boot lên thấy DISPENSING -> RecoveryUseCase xử lý (mục 13.3).
        dispenser.dispenseAsync(cmd.machineId(), cmd.productCode(), changeCoins);

        return SelectProductResult.accepted(cmd.productCode(), changeCoins);
    }
}
```

> **Design choice:** Đây chính là nơi "nối" các aggregate lại — điều mà domain layer cố tình **không** tự làm. Nếu `withdrawChange` hay bất kỳ bước `save` nào ném lỗi giữa chừng, transaction SQL rollback toàn bộ — tránh tình trạng trừ kho nhưng không giữ tiền lẻ.

> **Design choice — thứ tự "ghi DB rồi mới kích motor" (write-ahead) là bắt buộc.** Nếu làm ngược lại (kích motor rồi mới ghi DB), mất điện ở giữa sẽ tạo ra tình huống **hàng đã rơi ra mà hệ thống không biết** — mất hàng, không có bản ghi, đối soát không khớp. Làm đúng thứ tự trên, tình huống xấu nhất là "DB nói `DISPENSING` mà không rõ hàng đã rơi chưa" — vẫn tệ, nhưng **phát hiện được** và có quy trình xử lý. Nguyên tắc chung của mọi hệ thống có side effect không thể rollback: **ghi ý định xuống trước, thực thi sau.**

> **Trade-off có ý thức:** Trừ kho ở pha 1 nghĩa là nếu nhả hàng fail, phải **cộng trả lại** kho ở pha 2 (compensating action). Cách ngược lại — trừ kho sau khi nhả thành công — tránh được việc bù trừ nhưng mở ra race: hai request song song cùng thấy "còn 1 hàng" và cùng được chấp nhận. Giữ chỗ trước rồi bù trừ là lựa chọn đúng khi **oversell tệ hơn undersell** — giống seat locking ở bài Movie.

### 8.2b. ConfirmDispenseUseCase (pha 2 — chốt hoặc bồi hoàn)

```java
public class ConfirmDispenseUseCase {
    private final VendingMachineRepository machineRepo;
    private final InventoryRepository inventoryRepo;
    private final CashBoxRepository cashBoxRepo;
    private final TransactionRepository transactionRepo;
    private final Clock clock;

    /** Hardware báo hàng đã rơi xuống khay. */
    public void onDispensed(MachineId machineId) {
        VendingMachine machine = machineRepo.findById(machineId).orElseThrow();
        ProductCode code = machine.getSelectedProductCode();
        Money price = machine.getPendingPrice();

        // BEGIN TRANSACTION
        OperationResult result = machine.confirmDispensed();   // -> DISPENSED, về IDLE
        machineRepo.save(machine);
        transactionRepo.save(Transaction.completed(machineId, code, price, result.getChangeDue(), clock));
        // COMMIT
    }

    /** Hardware báo motor kẹt / hàng không rơi -> bồi hoàn toàn bộ. */
    public void onDispenseFailed(MachineId machineId) {
        VendingMachine machine = machineRepo.findById(machineId).orElseThrow();
        Inventory inventory = inventoryRepo.findByMachineId(machineId).orElseThrow();
        CashBox cashBox     = cashBoxRepo.findByMachineId(machineId).orElseThrow();
        ProductCode code    = machine.getSelectedProductCode();

        // BEGIN TRANSACTION
        OperationResult result = machine.dispenseFailed();     // -> REFUNDED, về IDLE
        inventory.restoreStock(code);                          // bù trừ: trả lại hàng đã giữ
        inventory.markSlotJammed(code);                        // chặn bán tiếp slot hỏng
        cashBox.depositAll(machine.getReservedChangeCoins());  // bù trừ: trả lại xu đã giữ

        machineRepo.save(machine);
        inventoryRepo.save(machineId, inventory);
        cashBoxRepo.save(machineId, cashBox);
        transactionRepo.save(Transaction.failedDispense(machineId, code, result.getRefundedAmount(), clock));
        // COMMIT
    }
}
```

> **Design choice:** Khi nhả hàng fail, máy **đánh dấu slot là `JAMMED`** chứ không chỉ hoàn tiền. Nếu không, khách tiếp theo chọn đúng slot đó sẽ fail y hệt — máy "ăn tiền rồi trả lại" liên tục, tạo hàng loạt bản ghi `FAILED_DISPENSE` và trải nghiệm tệ. Đây là dạng **circuit breaker ở mức slot**: một lần hỏng vật lý thì cô lập nó lại và báo cho đội bảo trì (mục 16.2), thay vì thử lại vô hạn.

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
    pending_price_cents    INT         NULL,       -- giá đã chốt khi vào DISPENSING
    reserved_change_json   JSON        NULL,       -- xu đã giữ để trả thừa, dùng khi bồi hoàn
    dispense_started_at    DATETIME    NULL,       -- để phát hiện DISPENSING treo (mục 13.3)
    version                INT         NOT NULL DEFAULT 0   -- optimistic locking
);

CREATE TABLE slot (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    machine_id  BIGINT NOT NULL,
    product_id  BIGINT NOT NULL,
    quantity    INT    NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'OK',   -- OK | JAMMED | DISABLED
    version     INT    NOT NULL DEFAULT 0,           -- optimistic locking cho Inventory
    FOREIGN KEY (machine_id) REFERENCES machine(id),
    FOREIGN KEY (product_id) REFERENCES product(id),
    UNIQUE KEY uq_machine_product (machine_id, product_id),
    CONSTRAINT ck_slot_qty CHECK (quantity >= 0)     -- invariant ở tầng DB
);

CREATE TABLE cash_box_entry (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    machine_id          BIGINT NOT NULL,
    denomination_cents  INT    NOT NULL,   -- 1, 5, 10, 25
    quantity            INT    NOT NULL,
    version             INT    NOT NULL DEFAULT 0,   -- optimistic locking cho CashBox
    FOREIGN KEY (machine_id) REFERENCES machine(id),
    UNIQUE KEY uq_machine_denom (machine_id, denomination_cents),
    CONSTRAINT ck_cash_qty CHECK (quantity >= 0)
);

CREATE TABLE transaction (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    machine_id          BIGINT      NOT NULL,
    product_code        VARCHAR(10) NOT NULL,
    amount_paid_cents   INT         NOT NULL,
    change_cents        INT         NOT NULL,
    status              VARCHAR(20) NOT NULL,   -- COMPLETED | REFUNDED | FAILED_NO_CHANGE | FAILED_DISPENSE
    created_at          DATETIME    NOT NULL,
    FOREIGN KEY (machine_id) REFERENCES machine(id),
    -- Query phổ biến nhất: doanh thu/lịch sử của MỘT máy trong MỘT khoảng thời gian
    INDEX idx_machine_time (machine_id, created_at)
);

-- Chống double-charge khi client retry (mục 12)
CREATE TABLE idempotency_record (
    idempotency_key  VARCHAR(64) PRIMARY KEY,
    machine_id       BIGINT      NOT NULL,
    endpoint         VARCHAR(80) NOT NULL,
    request_hash     CHAR(64)    NOT NULL,   -- SHA-256 của body, phát hiện key bị tái dùng sai
    response_body    JSON        NOT NULL,
    created_at       DATETIME    NOT NULL,
    INDEX idx_created (created_at)           -- để job dọn bản ghi cũ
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

> **Design choice:** `version` là cột **optimistic locking** — khi `save()` update, câu lệnh kèm `WHERE id = ? AND version = ?` và `SET version = version + 1`; nếu 0 dòng bị ảnh hưởng nghĩa là có request khác đã sửa bản ghi này trước, Use Case ném `OptimisticLockException` thay vì âm thầm ghi đè. Đây là bản DB-level của vấn đề **thread safety** đã bàn ở mục 5.4 — lúc đó khóa `synchronized` trong 1 JVM, giờ nhiều instance/nhiều pod cùng truy cập 1 DB nên cần khóa ở tầng dữ liệu.

> **Design choice:** `slot` và `cash_box_entry` **cũng phải có `version`**, không chỉ `machine`. Bản đầu tiên chỉ đặt version ở `machine` là một lỗ hổng thật: `InventoryRepository.save()` ghi đè nguyên snapshot tồn kho (mục 9.4), nên nếu admin restock trong lúc khách đang mua, một trong hai thay đổi **biến mất không dấu vết** (lost update). Quy tắc: **mọi aggregate được load-sửa-ghi đều cần cơ chế phát hiện xung đột riêng**, vì mỗi aggregate có vòng đời độc lập (đúng lý do ta tách chúng ra ở mục 7.2).
>
> Với những thao tác chỉ là delta thuần (trừ 1 hàng), một lựa chọn nhẹ hơn optimistic locking là update có điều kiện, để DB tự trọng tài:
> ```sql
> UPDATE slot SET quantity = quantity - 1
>  WHERE machine_id = ? AND product_id = ? AND quantity > 0 AND status = 'OK';
> -- 0 dòng ảnh hưởng = hết hàng hoặc slot hỏng, không cần đọc trước
> ```
> Cách này nhanh và không bao giờ conflict, nhưng **bỏ qua domain model** — logic nằm trong SQL thay vì trong `Inventory`. Đánh đổi chấp nhận được cho hot path đơn giản; giữ optimistic locking cho các thao tác cần domain rule đầy đủ (restock, thu tiền).

> **Design choice:** `CHECK (quantity >= 0)` là **lớp phòng thủ cuối cùng**. Domain đã chặn tồn kho âm rồi, nhưng constraint ở DB bảo vệ trước cả những đường ghi không đi qua domain (script migration, sửa tay lúc sự cố, bug ở một service khác). Với dữ liệu là tiền và hàng tồn, invariant nên được khẳng định ở **mọi tầng có thể**.

### 9.2. Persistence Entity (POJO ánh xạ 1-1 với bảng)

```java
// Không phụ thuộc framework — nếu dùng JPA thật, thêm @Entity/@Table/@Column tương ứng.
public class MachineEntity {
    public Long id;
    public String location;
    public String status;
    public int balanceCents;
    public String selectedProductCode;
    public Integer pendingPriceCents;      // null khi không ở DISPENSING
    public String reservedChangeJson;
    public Instant dispenseStartedAt;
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
        Money pendingPrice   = e.pendingPriceCents == null ? null : Money.ofCents(e.pendingPriceCents);
        return VendingMachine.rehydrate(new MachineId(e.id), status,
                                        Money.ofCents(e.balanceCents), selected, pendingPrice);
    }
    public static MachineEntity toEntity(VendingMachine m, int expectedVersion) {
        MachineEntity e = new MachineEntity();
        e.id = m.getId().value();
        e.status = m.getStatusForPersistence().name();
        e.balanceCents = m.getBalance().toCents();
        e.selectedProductCode = m.getSelectedProductCode() == null ? null : m.getSelectedProductCode().getValue();
        e.pendingPriceCents = m.getPendingPrice() == null ? null : m.getPendingPrice().toCents();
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

> **Lưu ý — bản dưới đây cố tình rút gọn hai thứ, sẽ được bổ sung sau:** (1) chưa có `Idempotency-Key`, nên client retry sẽ bị tính tiền hai lần — xem **mục 12**; (2) `adminId` đang được nhận như tham số do client truyền vào, tức là ai cũng tự xưng admin được — xem **mục 16.1** để biết cách đúng. Đừng dùng nguyên bản `AdminController` bên dưới.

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

### 11.1. Chọn sản phẩm & nhả hàng — hai pha, đi qua đủ 4 lớp

```mermaid
sequenceDiagram
    participant U as User (App/Kiosk)
    participant C as VendingMachineController
    participant UC as SelectProductUseCase
    participant M as VendingMachine (domain)
    participant I as Inventory (domain)
    participant CB as CashBox (domain)
    participant DB as MySQL
    participant HW as Dispenser (hardware)

    Note over U,HW: PHA 1 — kiểm tra & giữ chỗ
    U->>C: POST /machines/1/selection {code: A1}
    C->>UC: execute(SelectProductCommand)
    UC->>DB: load machine, inventory, cash_box
    DB-->>UC: rows
    UC->>I: findProduct(A1), isAvailable(A1)
    I-->>UC: price, inStock
    UC->>CB: canMakeChange(balance - price)
    CB-->>UC: true
    UC->>M: selectProduct(A1, price, true)
    M-->>UC: OperationResult.ACCEPTED (state -> DISPENSING)
    UC->>I: reduceStock(A1)
    UC->>CB: withdrawChange(change)
    UC->>DB: BEGIN, save machine(DISPENSING)/inventory/cash_box, COMMIT
    Note right of DB: write-ahead: ghi ý định TRƯỚC khi kích motor
    UC->>HW: dispenseAsync(A1, changeCoins)
    UC-->>C: SelectProductResult.accepted(A1, changeCoins)
    C-->>U: 202 {status: ACCEPTED}

    Note over U,HW: PHA 2 — hardware báo kết quả về
    alt Nhả hàng thành công
        HW->>C: callback dispensed
        C->>UC: ConfirmDispenseUseCase.onDispensed(machineId)
        UC->>M: confirmDispensed()
        M-->>UC: DISPENSED(change), state -> IDLE
        UC->>DB: BEGIN, save machine + transaction(COMPLETED), COMMIT
    else Motor kẹt / hàng không rơi
        HW->>C: callback failed
        C->>UC: ConfirmDispenseUseCase.onDispenseFailed(machineId)
        UC->>M: dispenseFailed()
        M-->>UC: REFUNDED(toàn bộ balance), state -> IDLE
        UC->>I: restoreStock(A1), markSlotJammed(A1)
        UC->>CB: depositAll(reservedChangeCoins)
        UC->>DB: BEGIN, save machine/inventory/cash_box + transaction(FAILED_DISPENSE), COMMIT
    end
```

> **Design choice:** Pha 1 trả `202 Accepted`, không phải `200 OK` — vì tại thời điểm đó **hàng chưa thực sự rơi ra**. Trả `200 {DISPENSED}` khi motor còn đang quay là nói dối client. Client theo dõi kết quả cuối qua `GET /machines/{id}/status` hoặc server-sent event.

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

## 12. Idempotency: chống mất tiền khi client retry

Đây là lỗ hổng lớn nhất của mọi API dính tới tiền, và cũng là thứ dễ bị bỏ quên nhất khi thiết kế trên giấy.

**Kịch bản:** khách bấm nút bỏ xu. Request `POST /machines/1/coins` tới server, server ghi `balance += 25` thành công, nhưng **response bị mất trên đường về** (mạng chập chờn, kiosk timeout). Client thấy lỗi và retry. Kết quả: khách bỏ 1 đồng nhưng bị cộng 50 cent. Với `selectProduct` thì tệ hơn — retry có thể nhả hai món hàng.

Bản chất vấn đề: HTTP retry là **at-least-once**, nhưng nghiệp vụ tiền bạc cần **exactly-once**. Không có cách nào để client phân biệt "request chưa tới server" với "request đã xử lý xong nhưng response mất". Vì vậy **server phải chịu trách nhiệm khử trùng lặp**.

### 12.1. Idempotency key

Client sinh một khóa duy nhất cho **mỗi ý định nghiệp vụ** (không phải mỗi lần gửi HTTP) và gửi kèm; mọi lần retry của cùng ý định đó dùng lại đúng khóa cũ:

```
POST /machines/1/coins
Idempotency-Key: 8f14e45f-ea6f-4b6f-9d2c-0a3b5c7d9e11
{ "coinType": "QUARTER" }
```

```java
public class IdempotentExecutor {
    private final IdempotencyRepository repo;

    /**
     * Chạy action đúng MỘT lần cho mỗi key. Lần gọi lại trả về response đã lưu.
     * Bản ghi idempotency được ghi TRONG CÙNG transaction với thay đổi nghiệp vụ —
     * nếu tách ra hai transaction thì crash ở giữa lại sinh ra chính vấn đề cần chống.
     */
    public <T> T execute(String key, String endpoint, String requestHash, Supplier<T> action) {
        Optional<IdempotencyRecord> existing = repo.find(key);
        if (existing.isPresent()) {
            IdempotencyRecord rec = existing.get();
            // Cùng key nhưng body khác -> client dùng sai key, phải báo lỗi thay vì trả nhầm
            if (!rec.requestHash().equals(requestHash)) {
                throw new IdempotencyKeyReusedException(key);
            }
            return deserialize(rec.responseBody());
        }
        // BEGIN TRANSACTION
        T result = action.get();
        repo.save(new IdempotencyRecord(key, endpoint, requestHash, serialize(result), clock.instant()));
        // COMMIT  <- ghi UNIQUE key; nếu hai request song song, một cái sẽ vi phạm PK và retry đọc kết quả
        return result;
    }
}
```

> **Design choice:** `PRIMARY KEY (idempotency_key)` trong bảng `idempotency_record` (mục 9.1) không chỉ để tra cứu — nó là **cơ chế loại trừ**. Hai request song song cùng key: một cái commit thành công, cái còn lại nhận lỗi duplicate key, bắt lại và đọc response đã lưu. Để DB làm trọng tài rẻ và đúng hơn là tự khóa ở tầng ứng dụng.

> **Design choice:** Lưu cả `request_hash`. Nếu client tái dùng một key cho body khác (bug phổ biến khi key sinh theo session thay vì theo ý định), server trả `422` thay vì âm thầm trả về response của giao dịch khác — im lặng ở đây nghĩa là trả nhầm kết quả cho khách.

### 12.2. Phân loại endpoint theo yêu cầu idempotency

| Endpoint | Idempotency-Key | Lý do |
|---|---|---|
| `POST /coins` | **Bắt buộc** | Retry = cộng tiền hai lần |
| `POST /selection` | **Bắt buộc** | Retry = nhả hai món / trừ kho hai lần |
| `POST /cancel` | Không bắt buộc | Tự nhiên idempotent: hoàn tiền lần hai trên số dư 0 là no-op |
| `POST /admin/restock` | **Bắt buộc** | Retry = cộng kho hai lần |
| `POST /admin/collect-cash` | **Bắt buộc** | Retry = ghi nhận thu tiền hai lần, sai đối soát |
| `GET /status` | Không áp dụng | Read-only |

> **Design choice:** Bản ghi idempotency có TTL (vd 24 giờ) và một job dọn định kỳ dùng `idx_created`. Giữ vĩnh viễn là rác dữ liệu; giữ quá ngắn thì retry muộn lọt lưới. 24 giờ dài hơn mọi cửa sổ retry hợp lý của client.

---

## 13. Nhả hàng vật lý: failure mode và khôi phục

Phần lớn bài OOD dừng ở `System.out.println("Đã nhả hàng")`. Trong hệ thống thật, đây là nơi **duy nhất** có side effect **không thể rollback**: hàng đã rơi xuống khay thì không lấy lại được. Mọi thiết kế xung quanh nó phải xuất phát từ sự thật đó.

### Sơ đồ trạng thái đầy đủ (bản vận hành)

So với mục 3.1: thêm `MAINTENANCE`, và `DISPENSING` giờ có **hai lối ra** vì nhả hàng có thể thất bại. Đường nét đứt là các lối vào khi máy khởi động lại sau sự cố.

```mermaid
stateDiagram-v2
    direction TB

    state "IDLE" as IDLE
    state "HAS_MONEY" as HAS_MONEY
    state "DISPENSING<br/>đã giữ chỗ, motor đang chạy" as DISPENSING
    state "MAINTENANCE<br/>khóa với khách" as MAINT
    state check <<choice>>
    state recover <<choice>>

    [*] --> boot
    state "Khởi động máy" as boot
    boot --> recover : RecoveryUseCase
    recover --> IDLE : [trạng thái lưu = IDLE/HAS_MONEY]
    recover --> IDLE : [DISPENSING, dừng sớm]<br/>bồi hoàn toàn bộ
    recover --> MAINT : [DISPENSING, không xác định]<br/>NEEDS_REVIEW + cảnh báo

    IDLE      --> HAS_MONEY : insertCoin
    HAS_MONEY --> HAS_MONEY : insertCoin
    HAS_MONEY --> IDLE      : refund / REFUNDED

    HAS_MONEY --> check     : selectProduct
    check --> HAS_MONEY  : [hết hàng] / OUT_OF_STOCK
    check --> HAS_MONEY  : [thiếu tiền] / INSUFFICIENT_FUNDS
    check --> IDLE       : [không đủ tiền lẻ]<br/>/ NO_CHANGE_AVAILABLE + hoàn tiền
    check --> DISPENSING : [đủ mọi điều kiện]<br/>/ ACCEPTED — giữ kho + giữ xu lẻ

    DISPENSING --> IDLE  : confirmDispensed / DISPENSED<br/>chốt tiền, trả tiền thừa
    DISPENSING --> IDLE  : dispenseFailed / REFUNDED<br/>bù trừ kho + xu, slot -> JAMMED

    IDLE  --> MAINT : admin enterMaintenance
    MAINT --> IDLE  : admin exitMaintenance

    note right of DISPENSING
        Số dư CHƯA bị tiêu ở trạng thái này.
        Tiền chỉ được chốt tại confirmDispensed.
        Nhờ vậy dispenseFailed hoàn được đủ tiền.
    end note
```

> **Design choice:** Điểm khác biệt cốt lõi so với sơ đồ mục 3.1 là `DISPENSING` có **hai lối ra thay vì một**. Một sơ đồ chỉ vẽ mũi tên "nhả xong → IDLE" đang ngầm khẳng định nhả hàng không bao giờ thất bại — và mọi thứ xây trên giả định đó (không có bù trừ, không có khôi phục, không có `pendingPrice`) sẽ sai theo. Vẽ đủ các lối ra thất bại **trước khi** viết code là cách rẻ nhất để phát hiện thiếu sót thiết kế.

### 13.1. DispenserPort — cổng ra hardware

```java
/** Port trong domain/application; adapter nằm ở Infrastructure. */
public interface DispenserPort {
    /**
     * Kích motor nhả hàng. Bất đồng bộ: trả về ngay, kết quả báo lại qua
     * ConfirmDispenseUseCase khi cảm biến xác nhận (hoặc khi hết timeout).
     */
    void dispenseAsync(MachineId machineId, ProductCode code, Map<Coin, Integer> changeCoins);
}
```

> **Design choice:** `dispenseAsync` **không trả `boolean`**. Một API đồng bộ `boolean dispense()` ngầm hứa rằng caller luôn biết kết quả — điều hardware không đảm bảo được: motor có thể quay xong mà cảm biến không thấy hàng rơi, hoặc mất điện giữa chừng. Chữ ký bất đồng bộ **buộc** người thiết kế phải xử lý trạng thái "chưa biết", thay vì để nó lộ ra dưới dạng bug lúc vận hành. Chọn chữ ký sao cho trường hợp khó không thể bị lờ đi là một kỹ năng thiết kế API quan trọng.

### 13.2. Bảng failure mode

| Sự cố | Máy đang ở | Xử lý | Bản ghi |
|---|---|---|---|
| Motor kẹt, cảm biến báo lỗi | `DISPENSING` | Hoàn toàn bộ tiền, trả lại kho + xu đã giữ, đánh dấu slot `JAMMED` | `FAILED_DISPENSE` |
| Motor quay, không có tín hiệu cảm biến trong 10s | `DISPENSING` | Như trên (coi như thất bại) — xem cảnh báo bên dưới | `FAILED_DISPENSE` |
| Mất điện sau khi commit, trước khi kích motor | `DISPENSING` | Boot lên: hàng chắc chắn chưa rơi → bồi hoàn | `FAILED_DISPENSE` |
| Mất điện **trong lúc** motor quay | `DISPENSING` | **Không xác định được** → xem 13.3 | `NEEDS_REVIEW` |
| Không đủ tiền lẻ | `HAS_MONEY` | Từ chối trước khi giữ chỗ, hoàn tiền | `FAILED_NO_CHANGE` |

> **Cảnh báo về timeout:** Coi timeout là thất bại có thể **hoàn tiền cho một món hàng đã rơi** (cảm biến hỏng chứ không phải motor hỏng) — máy vừa mất hàng vừa mất tiền. Đây là đánh đổi có ý thức: **thà thiệt hại cho nhà vận hành còn hơn ăn tiền của khách**, vì mất niềm tin của khách đắt hơn nhiều một chai nước. Nhưng phải kèm cảnh báo — tỷ lệ `FAILED_DISPENSE` do timeout tăng đột biến là dấu hiệu cảm biến hỏng hoặc có người khai thác lỗ hổng này.

### 13.3. RecoveryUseCase — máy khởi động lại thấy `DISPENSING`

Đây là câu hỏi mà bản thiết kế in-memory ở mục 4 không thể trả lời, và là lý do chính đáng nhất để persist trạng thái.

```java
public class RecoveryUseCase {
    /** Chạy khi máy boot, TRƯỚC khi nhận request đầu tiên của khách. */
    public void recoverOnStartup(MachineId machineId) {
        VendingMachine machine = machineRepo.findById(machineId).orElseThrow();
        if (machine.getStatusForPersistence() != MachineStatus.DISPENSING) {
            return;   // trạng thái sạch, không cần làm gì
        }

        // Máy chết giữa chừng. Không biết hàng đã rơi hay chưa.
        Duration stuck = Duration.between(machine.getDispenseStartedAt(), clock.instant());

        if (stuck.compareTo(MOTOR_CYCLE_TIME) < 0) {
            // Chết TRƯỚC khi motor kịp hoàn thành một chu kỳ -> gần như chắc chắn chưa rơi.
            confirmDispenseUseCase.onDispenseFailed(machineId);   // bồi hoàn đầy đủ
        } else {
            // Không xác định được. KHÔNG tự động quyết định chuyện tiền bạc.
            machine.enterMaintenance();                            // chặn khách dùng tiếp
            machineRepo.save(machine);
            transactionRepo.save(Transaction.needsReview(machineId, machine.getSelectedProductCode(),
                                                          machine.getBalance(), clock));
            alertPort.raise(Alert.machineNeedsManualReview(machineId));
        }
    }
}
```

> **Design choice:** Với trường hợp không xác định được, máy **vào `MAINTENANCE` và chờ người** thay vì tự đoán. Đoán sai theo hướng "coi như đã nhả" thì ăn tiền của khách; đoán sai theo hướng "coi như chưa nhả" thì bị khai thác (rút phích điện đúng lúc để vừa lấy hàng vừa được hoàn tiền). Khi cả hai hướng đoán đều có rủi ro thật, **leo thang cho con người** là câu trả lời đúng — kèm điều kiện bắt buộc: phải có kênh cảnh báo, và số lượng ca như vậy phải đủ hiếm để người xử lý xuể.

> **Design choice:** `recoverOnStartup` chạy **trước** khi mở cổng nhận request. Nếu để khách bỏ xu vào một máy còn đang mang trạng thái `DISPENSING` cũ, tiền của người mới sẽ bị trộn với giao dịch dở dang của người trước — hỏng hoàn toàn khả năng đối soát.

---

## 14. Chiến lược kiểm thử

Một thiết kế state machine mà không kèm test spec thì mới đi được nửa đường. Điểm mạnh của bài này là toàn bộ hành vi **có thể sinh ra test một cách máy móc**.

### 14.1. Bảng chuyển trạng thái đầy đủ — vừa là tài liệu, vừa là test spec

Sơ đồ mermaid ở mục 3.1 chỉ vẽ happy path. Bảng dưới liệt kê **mọi ô** state × event, kể cả ô không hợp lệ — mỗi ô là một test case:

| | `insertCoin` | `selectProduct` | `refund` | `confirmDispensed` | `dispenseFailed` |
|---|---|---|---|---|---|
| **IDLE** | → `HAS_MONEY`, `OK` | `INVALID_STATE` | `INVALID_STATE` | `INVALID_STATE` | `INVALID_STATE` |
| **HAS_MONEY** | → `HAS_MONEY`, `OK` | hết hàng → `OUT_OF_STOCK` (giữ nguyên)<br>thiếu tiền → `INSUFFICIENT_FUNDS` (giữ nguyên)<br>không đủ lẻ → `NO_CHANGE_AVAILABLE` → `IDLE`<br>đủ đk → `DISPENSING`, `ACCEPTED` | → `IDLE`, `REFUNDED` | `INVALID_STATE` | `INVALID_STATE` |
| **DISPENSING** | `INVALID_STATE` (trả xu lại ngay) | `INVALID_STATE` | `INVALID_STATE` | → `IDLE`, `DISPENSED` | → `IDLE`, `REFUNDED` |
| **MAINTENANCE** | `INVALID_STATE` (trả xu lại ngay) | `INVALID_STATE` | → `IDLE`, `REFUNDED` | `INVALID_STATE` | `INVALID_STATE` |

```java
@ParameterizedTest
@MethodSource("transitionTable")   // sinh trực tiếp từ bảng trên
void stateTransitionsMatchSpec(MachineStatus from, Event event,
                                MachineStatus expectedTo, OperationResult.Status expectedStatus) {
    VendingMachine machine = TestFixtures.machineIn(from);
    OperationResult result = event.applyTo(machine);
    assertThat(result.getStatus()).isEqualTo(expectedStatus);
    assertThat(machine.getStatusForPersistence()).isEqualTo(expectedTo);
}
```

> **Design choice:** Bảng đầy đủ ép ta trả lời cả những ô mà sơ đồ mũi tên cho phép bỏ qua — và chính những ô đó là nơi bug ẩn náu. Khi thêm state mới, bảng lập tức lộ ra `N` ô trống cần quyết định. Đây là lý do thực dụng để dùng bảng thay vì chỉ vẽ diagram.

### 14.2. Property-based test cho đổi tiền

Test theo ví dụ chỉ kiểm tra được những trường hợp ta **nghĩ ra được** — và bug greedy ở mục 5.1 chính là trường hợp không ai nghĩ ra. Property-based test sinh ngẫu nhiên hàng nghìn cấu hình kho xu và kiểm tra các **tính chất** phải luôn đúng:

```java
@Property
void neverRefusesChangeThatIsActuallyPossible(
        @ForAll Map<Coin, Integer> coinStock,
        @ForAll @IntRange(min = 1, max = 500) int amount) {

    boolean possible = bruteForceExists(coinStock, amount);   // vét cạn, chậm nhưng chắc chắn đúng
    boolean planned  = new ChangeDispenser(coinStock).planChange(amount).isPresent();

    assertThat(planned).isEqualTo(possible);   // greedy sẽ FAIL property này
}

@Property
void planAlwaysSumsToExactAmount(@ForAll Map<Coin, Integer> coinStock,
                                  @ForAll @IntRange(min = 1, max = 500) int amount) {
    new ChangeDispenser(coinStock).planChange(amount).ifPresent(plan -> {
        int total = plan.entrySet().stream().mapToInt(e -> e.getKey().getValue() * e.getValue()).sum();
        assertThat(total).isEqualTo(amount);
        plan.forEach((coin, n) -> assertThat(n).isLessThanOrEqualTo(coinStock.getOrDefault(coin, 0)));
    });
}
```

> **Design choice:** Đối chiếu cài đặt nhanh với một cài đặt **vét cạn chậm nhưng hiển nhiên đúng** là kỹ thuật rất mạnh cho các bài toán tổ hợp. Bản vét cạn không bao giờ chạy production, nó chỉ tồn tại trong test làm oracle.

### 14.3. Invariant test — tiền không được sinh ra hay biến mất

Test quan trọng nhất của cả hệ thống, chạy ở mức tích hợp sau một chuỗi thao tác ngẫu nhiên:

```
Σ tiền khách bỏ vào
  = Σ giá hàng đã bán
  + Σ tiền thừa đã trả
  + Σ tiền đã hoàn (cancel + dispense fail)
  + số dư đang giữ
```

```java
@Test
void moneyIsNeverCreatedOrDestroyed() {
    var sim = new MachineSimulator(seed);
    sim.runRandomOperations(10_000);       // bỏ xu, chọn, hủy, fail nhả hàng, restock, thu tiền...

    assertThat(sim.totalInserted())
        .isEqualTo(sim.totalRevenue()
                 .plus(sim.totalChangeReturned())
                 .plus(sim.totalRefunded())
                 .plus(sim.currentBalance()));

    // Và tương tự cho hàng: kho ban đầu + đã restock = kho hiện tại + đã bán
    assertThat(sim.initialStock() + sim.totalRestocked())
        .isEqualTo(sim.currentStock() + sim.totalSold());
}
```

> **Design choice:** Đây là dạng test bắt được lớp bug mà unit test bỏ lọt: bù trừ thiếu khi nhả hàng fail, quên trả lại xu đã giữ, double-count khi retry. Với hệ thống tài chính, **invariant toàn cục** đáng giá hơn nhiều test từng method riêng lẻ.

### 14.4. Test theo tầng

| Tầng | Kiểm thử bằng | Không cần |
|---|---|---|
| Domain (`VendingMachine`, `CashBox`, `Inventory`) | Unit test thuần, `Clock.fixed`, không mock | DB, framework, mock library |
| Application (Use Case) | In-memory fake repository | DB thật |
| Infrastructure (Repository) | Testcontainers MySQL — kiểm tra SQL, optimistic locking, constraint | Domain logic |
| Presentation (Controller) | Test map request/response, mock Use Case | DB, domain |

> **Design choice:** Domain test dùng **fake** (cài đặt in-memory thật sự) chứ không phải **mock** (kịch bản gọi được lập trình sẵn). Mock buộc test phải biết chính xác Use Case gọi repository bao nhiêu lần theo thứ tự nào — sửa cách cài đặt là test đỏ dù hành vi không đổi. Fake chỉ quan tâm kết quả, nên test bền hơn nhiều. Đây là lợi ích cụ thể của Repository port ở mục 7.5, không chỉ là lý thuyết Clean Architecture.

---

## 15. Quy mô dữ liệu và vòng đời

Ước lượng trước khi thiết kế lưu trữ — con số quyết định kiến trúc, không phải cảm tính:

- 10.000 máy, mỗi máy ~50 giao dịch/ngày → **500K bản ghi/ngày**, ~180 triệu/năm.
- Bảng `transaction` với ~60 byte/dòng → ~11 GB/năm, chưa tính index.
- Tải ghi trung bình chỉ ~6 TPS — **rất nhẹ**. Nhưng phân bố cực lệch: giờ nghỉ trưa có thể gấp 20 lần.

Kết luận: **MySQL đơn instance thừa sức về throughput**; vấn đề thật là **tăng trưởng dữ liệu**, không phải QPS. Xử lý:

```sql
-- Partition theo tháng: DROP PARTITION cũ là thao tác tức thời,
-- trong khi DELETE 15 triệu dòng sẽ khóa bảng và làm phình binlog.
ALTER TABLE transaction
  PARTITION BY RANGE (TO_DAYS(created_at)) (
    PARTITION p2026_01 VALUES LESS THAN (TO_DAYS('2026-02-01')),
    PARTITION p2026_02 VALUES LESS THAN (TO_DAYS('2026-03-01'))
    -- ... job tự tạo partition tháng tới
  );
```

| Dữ liệu | Giữ nóng | Sau đó |
|---|---|---|
| `transaction` | 13 tháng (so sánh cùng kỳ năm trước) | Archive sang object storage dạng Parquet, drop partition |
| `admin_action_log` | 7 năm | Giữ nguyên — yêu cầu kiểm toán |
| `idempotency_record` | 24 giờ | Xóa hẳn |
| `machine`, `slot`, `cash_box_entry` | Vĩnh viễn | Kích thước cố định theo số máy, không tăng theo thời gian |

> **Design choice:** Báo cáo doanh thu **không query trực tiếp bảng `transaction`**. Một job nightly tổng hợp sang `daily_machine_revenue (machine_id, date, total_cents, tx_count)` — bảng nhỏ hơn hàng nghìn lần, và quan trọng hơn là **tách tải analytics khỏi đường ghi của giao dịch**. Đây là bước đầu tiên hướng tới CQRS mà chưa cần đến hạ tầng phức tạp.

> **Design choice:** Index `(machine_id, created_at)` đặt theo đúng thứ tự cột của query thực tế (lọc bằng `=` trước, khoảng bằng `BETWEEN` sau). Đảo thứ tự thành `(created_at, machine_id)` sẽ khiến index gần như vô dụng cho truy vấn "lịch sử của máy X trong tháng này".

---

## 16. Bảo mật, quan sát và đối soát

### 16.1. Bảo mật — lỗ hổng rõ ràng nhất của bản mục 10

`AdminController` ở mục 10 nhận `adminId` như **một tham số String do client truyền vào**. Nghĩa là bất kỳ ai gọi được endpoint đó đều có thể tự xưng là admin bất kỳ và thu sạch tiền trong máy. Danh tính **không bao giờ được lấy từ tham số do client cung cấp** — nó phải được rút ra từ credential đã xác thực:

```java
// SAI — client tự khai mình là ai
public CollectCashResponse collectCash(String machineId, String adminId) { ... }

// ĐÚNG — danh tính đến từ token đã verify, adminId chỉ dùng để ghi log
public CollectCashResponse collectCash(String machineId, @AuthenticatedPrincipal AdminPrincipal admin) {
    authz.require(admin, Permission.COLLECT_CASH, new MachineId(machineId));
    ...
}
```

| Mối đe dọa | Biện pháp |
|---|---|
| Giả mạo admin | OIDC/JWT đã verify chữ ký; `adminId` lấy từ claim, không từ body |
| Admin hợp lệ thao tác máy không thuộc quyền | Authorization theo tài nguyên: kiểm tra admin có quyền trên đúng `machineId` |
| Giả mạo máy (gửi telemetry giả, tự khai đã bán hàng) | **mTLS với client certificate riêng cho từng máy**; `machineId` lấy từ CN của cert |
| Replay request cũ | Idempotency key + timestamp + cửa sổ chấp nhận hẹp |
| Xu giả / thao túng cảm biến | Thuộc về hardware, nhưng phần mềm phải phát hiện bất thường: tỷ lệ `FAILED_DISPENSE` cao bất thường ở một máy |
| Kỹ thuật viên gian lận khi thu tiền | Đối soát ở 16.3 — chênh lệch giữa tiền đếm được và tiền hệ thống tính |

### 16.2. Domain Events + Transactional Outbox

Nhiều việc phải xảy ra sau một giao dịch: cảnh báo hết hàng cho đội restock, cảnh báo hòm tiền đầy, tạo ticket cho slot kẹt. Gọi trực tiếp sang service khác ngay trong Use Case tạo ra **dual-write**: nếu gửi message thành công nhưng transaction DB rollback, ta có cảnh báo cho một sự kiện chưa từng xảy ra — và ngược lại.

**Transactional Outbox** giải quyết bằng cách ghi event vào **cùng một transaction** với thay đổi nghiệp vụ:

```sql
CREATE TABLE outbox_event (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    aggregate_id  VARCHAR(50) NOT NULL,
    event_type    VARCHAR(50) NOT NULL,   -- ProductSoldOut | SlotJammed | CashBoxNearlyFull | ...
    payload       JSON        NOT NULL,
    created_at    DATETIME    NOT NULL,
    published_at  DATETIME    NULL,
    INDEX idx_unpublished (published_at, id)
);
```

```java
// Trong cùng BEGIN/COMMIT với việc trừ kho
if (inventory.isAvailable(code) == false) {
    outbox.append(new ProductSoldOut(machineId, code, clock.instant()));
}
```

Một publisher chạy nền đọc các dòng `published_at IS NULL`, đẩy sang message queue rồi đánh dấu đã gửi. Nếu publisher chết giữa chừng, event vẫn nằm nguyên trong DB và được gửi lại — **at-least-once**, nên consumer phải idempotent (cùng nguyên tắc ở mục 12).

| Event | Consumer | Hành động |
|---|---|---|
| `ProductSoldOut` | Route planning | Xếp máy vào lịch restock |
| `SlotJammed` | Field service | Tạo ticket bảo trì |
| `CashBoxNearlyFull` | Route planning | Xếp lịch thu tiền (hòm đầy = máy không nhận thêm xu được) |
| `MachineNeedsManualReview` | On-call | Cảnh báo ngay, có giao dịch treo cần người quyết |
| `TransactionCompleted` | Analytics | Cập nhật bảng doanh thu |

> **Design choice:** Chọn outbox thay vì gọi queue trực tiếp vì tính nhất quán quan trọng hơn độ trễ ở đây — chậm vài giây để gửi cảnh báo restock là hoàn toàn chấp nhận được, còn cảnh báo sai hoặc mất cảnh báo thì không.

### 16.3. Đối soát tiền mặt — nghiệp vụ thật luôn có

Khi kỹ thuật viên thu tiền, họ đếm được một con số. Hệ thống cũng tính ra một con số. Hai số này phải khớp:

```
tiền đếm thực tế
  =? tiền lẻ dự trữ ban đầu
   + Σ xu khách bỏ vào (từ transaction)
   − Σ tiền thừa đã trả
   − Σ tiền đã hoàn
```

Chênh lệch không bao giờ là "nhiễu" — nó luôn có nguyên nhân: xu kẹt trong máng, cảm biến đếm sai, giao dịch treo chưa xử lý, hoặc gian lận. Mỗi lần thu tiền tạo một `ReconciliationRecord`; chênh lệch vượt ngưỡng thì cảnh báo và không cho đóng phiên.

### 16.4. Chỉ số cần theo dõi

| Chỉ số | Vì sao quan trọng | Ngưỡng cảnh báo |
|---|---|---|
| Tỷ lệ `FAILED_DISPENSE` theo slot | Phát hiện motor/slot hỏng sớm | > 2% trong 24h |
| Tỷ lệ `NO_CHANGE_AVAILABLE` | Máy đang từ chối doanh thu vì thiếu xu lẻ | > 1% |
| Thời gian ở `DISPENSING` (p99) | Motor chậm dần = sắp hỏng | p99 > 5s |
| Số máy ở `MAINTENANCE` | Doanh thu đang mất | Bất kỳ máy nào > 24h |
| Số giao dịch `NEEDS_REVIEW` | Nợ vận hành cần người xử lý | > 0 |
| Chênh lệch đối soát | Gian lận hoặc lỗi hệ thống | > 100 cent |

> **Design choice:** Các chỉ số này đều là **chỉ báo nghiệp vụ**, không phải chỉ báo kỹ thuật (CPU, memory). Với một hệ thống mà mỗi sự cố đều quy ra tiền hoặc trải nghiệm khách hàng, dashboard nên nói bằng ngôn ngữ đó. CPU vẫn cần theo dõi, nhưng nó không bao giờ là thứ đánh thức người trực lúc 3 giờ sáng ở hệ thống này.

---

## 17. Phản biện quan trọng: máy vật lý không nên phụ thuộc DB từ xa

Mục 6–11 đặt state machine **trong MySQL**: mỗi lần khách bỏ một đồng xu là một round-trip tới database. Đây là kiến trúc đúng cho một **kiosk/ứng dụng web có mạng ổn định**, nhưng **sai cho một máy bán hàng vật lý**, vì hai lý do không thể khắc phục bằng tối ưu:

1. **Tính sẵn sàng.** Máy đặt ở tầng hầm, sóng 4G chập chờn. Mất mạng 10 phút mà máy đứng hình là mất doanh thu và làm khách bực. Một chiếc máy bán hàng phải hoạt động được khi **không có mạng** — đó là yêu cầu cơ bản, không phải tính năng nâng cao.
2. **Độ trễ.** 150–300ms cho mỗi lần bỏ xu là cảm giác "máy bị đơ" với người đang đứng trước máy. Phản hồi của hardware phải ở mức chục mili giây.

### 17.1. Máy là authority của chính nó

```mermaid
flowchart LR
    subgraph Machine["Trên máy (edge) — luôn hoạt động, kể cả offline"]
        SM["State Machine + Domain<br/>(y hệt mục 7)"]
        LDB[("SQLite cục bộ<br/>machine/slot/cash_box/transaction/outbox")]
        SM --> LDB
    end
    subgraph Cloud["Backend"]
        ING["Ingest API"]
        CDB[("MySQL — read model,<br/>báo cáo, giám sát")]
        CMD["Command queue<br/>(đổi giá, maintenance)"]
        ING --> CDB
    end

    LDB -. "đẩy transaction + event<br/>(batch, retry, at-least-once)" .-> ING
    CMD -. "máy poll khi online" .-> SM
```

Điểm mấu chốt: **toàn bộ domain layer ở mục 7 không đổi một dòng**. Chỉ đổi cài đặt của Repository port — từ `MySqlVendingMachineRepository` sang `SqliteVendingMachineRepository`. Đây là lợi ích cụ thể, đo đếm được của Dependency Inversion ở mục 6, chứ không phải lý thuyết suông.

| Khía cạnh | Cloud-authoritative (mục 6–11) | Edge-authoritative (mục 17) |
|---|---|---|
| Mất mạng | Máy ngừng bán | Máy bán bình thường, đồng bộ sau |
| Độ trễ bỏ xu | 150–300ms | < 10ms |
| Nguồn sự thật | MySQL | SQLite trên máy; cloud là read model |
| Đổi giá | Có hiệu lực tức thì | Có độ trễ tới khi máy online |
| Đối soát | Tức thời | Trễ theo chu kỳ đồng bộ |
| Phù hợp với | Kiosk có mạng ổn định, máy ảo | Máy vật lý ngoài hiện trường |

> **Design choice:** Chiều dữ liệu là **một chiều lên trên** — máy đẩy sự thật đã xảy ra, cloud không bao giờ tự ý sửa trạng thái vận hành của máy. Cloud muốn tác động thì gửi **lệnh** vào hàng đợi, máy tự quyết định khi nào áp dụng (vd không đổi giá giữa lúc khách đang mua dở). Đây là mô hình quen thuộc của mọi hệ thống IoT: **edge autonomy + eventual consistency lên cloud**. Cố ép nhất quán mạnh giữa cloud và hàng nghìn thiết bị ngoài hiện trường là sai lầm kiến trúc kinh điển.

> **Design choice:** Cùng bảng `outbox_event` ở mục 16.2 phục vụ luôn việc đồng bộ — máy ghi transaction và outbox vào SQLite trong một transaction, một luồng nền đẩy lên cloud và đánh dấu. Mất mạng ba ngày thì outbox dồn lại ba ngày rồi gửi hết khi có mạng. Không cần cơ chế mới.

---

## 18. Các lựa chọn thay thế và đánh đổi

Phần này liệt kê những phương án đã **cân nhắc rồi loại**, kèm điều kiện để lựa chọn đảo chiều — thứ mà một bản thiết kế chỉ nói về phương án đã chọn không thể hiện được.

### 18.1. Cách hiện thực state machine

| Phương án | Ưu | Nhược | Khi nào chọn |
|---|---|---|---|
| **Polymorphic State class** (bài này dùng) | Hành vi mỗi state gọn trong một class; thêm state không sửa code cũ | Nhiều file; luồng chuyển bị phân tán, đọc code khó thấy bức tranh tổng thể | Hành vi mỗi state phức tạp, số state vừa phải |
| **Enum có behavior** (Java) | Gọn hơn nhiều, vẫn polymorphic, exhaustive `switch` được compiler kiểm tra | Không nhận được dependency qua constructor; khó test riêng từng state | State ít, logic mỗi state ngắn |
| **Table-driven** (`Map<(State, Event), Transition>`) | Toàn bộ luật ở **một chỗ**, dễ visualize, dễ đưa ra file config | Logic phức tạp khó nhét vào bảng; mất type safety | Số state lớn (>10), luật hay đổi, cần người không phải dev chỉnh |

> Với vending machine (4 state, 5 event, logic mỗi state vừa phải), polymorphic là điểm cân bằng tốt. Nếu số state vượt ~10 và ma trận chuyển trở nên thưa thớt khó theo dõi, table-driven đáng cân nhắc lại — bảng ở mục 14.1 khi đó trở thành chính cấu hình chạy production, không chỉ là tài liệu.

### 18.2. Ranh giới aggregate: tách 4 hay gộp 1?

Mục 7.2 tách `VendingMachine` / `Inventory` / `CashBox` / `Transaction` thành 4 aggregate. Cái giá phải trả là rất thật, cần nói thẳng:

- `SelectProductUseCase` phải load 3 aggregate, tự điều phối, tự bọc transaction — phức tạp hơn hẳn.
- Invariant xuyên aggregate ("không nhả hàng nếu không trả thừa được") **rơi xuống Application layer**, chỗ mà DDD nói không nên chứa business rule. Đây là mâu thuẫn có thật, không phải chi tiết nhỏ.
- Phải bù trừ thủ công khi nhả hàng fail (mục 8.2b).

**Phương án ngược lại:** một aggregate `Machine` chứa cả `Inventory` và `CashBox`. Khi đó `machine.selectProduct(code)` tự kiểm tra kho, tự tính tiền lẻ, tự trừ — invariant nằm gọn trong domain, một transaction, không cần bù trừ.

> **Đánh giá thật:** với **một máy vật lý**, phương án gộp có lẽ **đúng hơn** — mọi thứ trong một máy vốn thay đổi cùng nhau, và ranh giới nhất quán tự nhiên chính là chiếc máy. Tách 4 aggregate chỉ trả cổ tức khi (a) nhiều máy chia sẻ chung kho, hoặc (b) tần suất ghi cao tới mức khóa toàn bộ máy gây tranh chấp — mà với ~50 giao dịch/ngày/máy thì không bao giờ xảy ra. Bài này giữ cách tách để minh họa kỹ thuật DDD, nhưng **áp dụng máy móc "tách aggregate cho đúng sách" mà không xét tần suất ghi thực tế là một dạng over-engineering**.

### 18.3. Vì sao không Event Sourcing?

Dòng tiền là ứng viên kinh điển của Event Sourcing: lịch sử bất biến, audit trail miễn phí, tái dựng trạng thái tại bất kỳ thời điểm nào — đúng những thứ mục 16.3 đang cần.

**Lý do không chọn:** trạng thái hiện tại của máy rất nhỏ và đơn giản (một dòng), truy vấn phổ biến nhất là "trạng thái ngay bây giờ", và đội vận hành cần đọc DB trực tiếp lúc sự cố. Event Sourcing đánh đổi những thứ đó lấy khả năng truy vết mà ta đã đạt được 90% bằng bảng `transaction` + `admin_action_log` — với chi phí nhận thức thấp hơn nhiều.

> **Điều kiện đảo chiều:** nếu yêu cầu kiểm toán nâng lên mức "phải tái dựng chính xác trạng thái máy tại một thời điểm bất kỳ trong quá khứ", hoặc cần replay để phân tích, thì Event Sourcing cho `CashBox` (aggregate nhạy cảm nhất về tiền) là bước đi hợp lý — không nhất thiết áp dụng cho toàn hệ thống.

### 18.4. Các lựa chọn nhỏ hơn

| Quyết định | Đã chọn | Phương án khác | Lý do |
|---|---|---|---|
| Đổi tiền | DP có giới hạn số lượng | Greedy | Greedy từ chối sai giao dịch hợp lệ (mục 5.1) |
| Lỗi nghiệp vụ | `OperationResult` | Exception | Hết hàng/thiếu tiền là luồng bình thường, không phải ngoại lệ |
| Vi phạm invariant | Exception | `Result` | Là bug của dev, phải nổ to và sớm |
| Đồng thời | Optimistic locking | Pessimistic lock | Xung đột cực hiếm (1 người/máy); optimistic không giữ khóa |
| Trạng thái `DISPENSING` | State thật, có persist | Bỏ qua, coi nhả hàng là tức thời | Không xử lý được nhả hàng thất bại và crash giữa chừng |
| ID | Value Object | `String`/`long` trần | Compiler bắt lỗi truyền nhầm tham số |
| Thời gian | Inject `Clock` | `Instant.now()` | Không test được logic phụ thuộc thời gian |

---

## 19. Wrap Up

Bài này đi qua ba tầng độ sâu, và ranh giới giữa chúng chính là điều đáng nhớ nhất:

**Tầng 1 — Bài toán OOD (mục 1–5).** `VendingMachine` là context, các `State` đóng gói hành vi theo trạng thái, `Inventory` và `ChangeDispenser` tách riêng theo trách nhiệm. Bài học cốt lõi: **hành vi phụ thuộc trạng thái nên được đóng gói theo trạng thái**, thay vì rải cờ boolean và `switch` khắp nơi. Đây là câu trả lời đầy đủ cho 45 phút phỏng vấn.

**Tầng 2 — Hệ thống có persistence (mục 6–11).** Clean Architecture + DDD đặt State Pattern vào đúng chỗ của nó: domain thuần nghiệp vụ, không I/O, không phụ thuộc hạ tầng; Application điều phối và định ranh giới transaction; Infrastructure là chi tiết thay được. Điểm then chốt: **domain layer không đổi một dòng nào** khi chuyển từ MySQL sang SQLite ở mục 17 — đó là cách kiểm chứng thật sự rằng phân tầng đã đúng.

**Tầng 3 — Hệ thống vận hành thật (mục 12–18).** Đây là nơi thiết kế gặp thực tế, và cũng là nơi phân biệt rõ nhất người đã build hệ thống thật:

- **Nhả hàng có thể fail**, nên `DISPENSING` phải là state thật, được ghi trước khi kích motor, và phải có đường bồi hoàn cùng quy trình khôi phục sau crash.
- **Client sẽ retry**, nên mọi endpoint động tới tiền đều cần idempotency key.
- **Greedy sai** với kho xu hữu hạn — và chỉ property-based test mới bắt được.
- **Máy vật lý phải chạy được khi offline**, nên nguồn sự thật thuộc về máy, không phải cloud.
- **Có những tình huống không nên tự động quyết** (crash giữa lúc nhả hàng): leo thang cho con người là câu trả lời đúng.

Sợi chỉ xuyên suốt cả ba tầng là **"tiền của khách không bao giờ được biến mất"**. Mọi quyết định khó trong bài — giữ số dư suốt `DISPENSING`, kiểm tra tiền lẻ trước khi giữ chỗ, ghi DB trước khi kích motor, chọn hoàn tiền khi không chắc chắn — đều được suy ra từ đúng một invariant đó. Khi phỏng vấn, nêu invariant trước rồi dẫn xuất các quyết định từ nó sẽ thuyết phục hơn nhiều so với liệt kê pattern.

---

## 20. Further Reading: Các design pattern đã dùng

**State Pattern** (hành vi): cho phép một đối tượng thay đổi hành vi khi trạng thái nội bộ của nó thay đổi, như thể nó đổi sang một class khác. Ở đây `VendingMachine` ủy thác `insertCoin`/`selectProduct`/`refund`/`confirmDispensed` cho đối tượng `State` hiện tại. Dùng khi một đối tượng có nhiều trạng thái với hành vi khác nhau và bạn muốn tránh `if/switch` dựa trên trạng thái.

**Strategy Pattern** (hành vi): đóng gói các thuật toán có thể thay thế lẫn nhau vào các class riêng. Ở phần mở rộng dùng cho `PaymentMethod` (xu, thẻ, ví). State và Strategy có cấu trúc lớp giống nhau, nhưng khác ý định: State tự chuyển đổi giữa các trạng thái theo vòng đời, còn Strategy do client chọn một lần.

**Ports & Adapters / Dependency Inversion** (kiến trúc): domain định nghĩa interface (`VendingMachineRepository`, `DispenserPort`, `AlertPort`), hạ tầng cài đặt. Đây là thứ cho phép đổi MySQL sang SQLite ở mục 17 mà không đụng vào domain.

**Transactional Outbox** (tích hợp): ghi event vào cùng transaction với thay đổi nghiệp vụ, một publisher nền đẩy đi sau. Giải bài toán dual-write giữa DB và message queue (mục 16.2), đồng thời làm nền cho đồng bộ offline ở mục 17.

**Compensating Transaction** (tích hợp): khi không thể rollback một side effect (motor đã quay), thực hiện thao tác nghiệp vụ ngược lại để đưa hệ thống về trạng thái nhất quán — trả lại kho, trả lại xu đã giữ, hoàn tiền (mục 8.2b). Là hạt nhân của mẫu Saga.

**Singleton Pattern** (tạo dựng, tùy chọn): một máy vật lý thường chỉ có một instance `VendingMachine`; có thể dùng Singleton nếu muốn đảm bảo điều đó. Cân nhắc đánh đổi về khả năng test khi dùng Singleton — và lưu ý rằng ở kiến trúc mục 6 trở đi, tính duy nhất được đảm bảo bởi khóa chính trong DB chứ không phải bởi pattern này.