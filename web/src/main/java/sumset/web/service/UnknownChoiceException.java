package sumset.web.service;

// 候補にない文字が送られてきた時の例外。どの欄かを、TransactionFormの項目の名前で持つ。
public class UnknownChoiceException extends RuntimeException {

    private final String field;

    public UnknownChoiceException(String field) {
        super("候補に無い値が送られた: " + field);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
