package sumset.web.service;

// 金額の欄が届いていないカテゴリが在るときの例外。どのカテゴリかをIDで持つ。
// 画面からは起きない（画面を開いた後で、カテゴリが足された時など起きうる）。
public class MissingAmountException extends RuntimeException {

    private final Long categoryId;

    public MissingAmountException(Long categoryId) {
        super("金額の欄が届いていない: " + categoryId);
        this.categoryId = categoryId;
    }

    public Long getCategoryId() {
        return categoryId;
    }
}
